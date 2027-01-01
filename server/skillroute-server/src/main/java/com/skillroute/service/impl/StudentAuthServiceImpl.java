package com.skillroute.service.impl;

import com.skillroute.enums.EnableStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.skillroute.result.R;
import com.skillroute.domain.entity.Student;
import com.skillroute.mapper.InterviewSessionMapper;
import com.skillroute.mapper.PracticeSessionMapper;
import com.skillroute.mapper.StudentMapper;
import com.skillroute.mapper.WrongQuestionMapper;
import com.skillroute.redis.AuthRateLimiter;
import com.skillroute.redis.LoginLockManager;
import com.skillroute.redis.SessionManager;
import com.skillroute.context.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.utils.JwtUtil;
import com.skillroute.service.StudentAuthService;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.dto.UpdateProfileDto;
import com.skillroute.domain.vo.StudentLoginVo;
import com.skillroute.utils.AliOssUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import com.skillroute.domain.dto.LoginDto;
import com.skillroute.domain.dto.RegisterDto;
import com.skillroute.domain.vo.StudentBriefVo;
import com.skillroute.domain.vo.StudentLoginVo;
import com.skillroute.domain.vo.StudentProfileVo;
import com.skillroute.domain.vo.StudentStatsVo;
import com.skillroute.constant.AuthMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.AccountDisabledException;
import com.skillroute.exception.CredentialsException;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.FileInvalidException;
import com.skillroute.exception.OldPasswordException;
import com.skillroute.exception.SystemException;
import com.skillroute.exception.TokenInvalidException;
import com.skillroute.exception.ValidationException;

/**
 * A1 账号与认证（C 端）：注册 / 登录 / 登出 / 当前用户 / 修改资料 / 上传头像 / 修改密码。
 * X2 批 1：连错 5 次锁 5 分钟（423 10004）、IP+账号双频控（429 30006）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentAuthServiceImpl implements StudentAuthService {

    /** 头像大小上限（04 C-A1-06：JPG/PNG ≤2MB） */
    private static final long MAX_AVATAR_BYTES = 2L * 1024 * 1024;

    private final StudentMapper studentMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final InterviewSessionMapper interviewSessionMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final JwtService jwtService;
    private final SessionManager sessionManager;
    private final PasswordEncoder passwordEncoder;
    private final LoginLockManager loginLockManager;
    private final AuthRateLimiter authRateLimiter;
    private final AliOssUtil aliOssUtil;

    /**
     * C-A1-01 注册：唯一校验 → 加盐哈希 → 注册即登录（201）
     *
     * @param request 注册请求体
     * @param ip 客户端 IP（频控维度）
     * @return 登录态载荷（注册即登录）
     */
    @Transactional
    public StudentLoginVo register(RegisterDto request, String ip) {
        rateLimit(ip, request.getUsername());

        if (!Boolean.TRUE.equals(request.getAgreed())) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("agreed", AuthMessageConstant.AGREED_REQUIRED)));
        }
        long activeCount = studentMapper.selectCount(new QueryWrapper<Student>()
                .eq("username", request.getUsername()).eq("deleted", 0));
        if (activeCount > 0) {
            throw new DuplicateException(AuthMessageConstant.USERNAME_TAKEN);
        }
        String email = request.getEmail() == null || request.getEmail().isBlank() ? null : request.getEmail().trim();
        if (email != null) {
            long emailCount = studentMapper.selectCount(new QueryWrapper<Student>()
                    .eq("email", email).eq("deleted", 0));
            if (emailCount > 0) {
                throw new DuplicateException(AuthMessageConstant.EMAIL_TAKEN);
            }
        }

        Student student = new Student();
        student.setUsername(request.getUsername().trim());
        student.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        student.setEmail(email);
        studentMapper.insert(student);

        return issueSession(student);
    }

    /**
     * C-A1-02 登录：频控 → 锁定检查 → 密码校验 → 签发学员端 JWT → Redis 会话
     *
     * @param request 登录请求体
     * @param ip 客户端 IP（频控维度）
     * @return 登录态载荷（签发 token 并建立会话）
     */
    @Transactional
    public StudentLoginVo login(LoginDto request, String ip) {
        rateLimit(ip, request.getUsername());
        loginLockManager.checkLocked(JwtService.SIDE_STUDENT, request.getUsername());

        Student student = studentMapper.selectOne(new QueryWrapper<Student>()
                .eq("username", request.getUsername())
                .eq("deleted", 0));
        if (student == null || !passwordEncoder.matches(request.getPassword(), student.getPasswordHash())) {
            loginLockManager.recordFailure(JwtService.SIDE_STUDENT, request.getUsername());
            // 统一提示不区分（防枚举，04 C-A1-02）
            throw new CredentialsException(AuthMessageConstant.CREDENTIALS_ERROR);
        }
        if (student.getStatus() == EnableStatus.DISABLED) {
            throw new AccountDisabledException(AuthMessageConstant.ACCOUNT_DISABLED);
        }

        loginLockManager.reset(JwtService.SIDE_STUDENT, request.getUsername());
        student.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        studentMapper.updateById(student);

        return issueSession(student);
    }

    /**
     * C-A1-03 登出：删除会话（重复登出幂等成功，04 C-A1-03）
     *
     * @param user 当前登录学员（登出撤销会话）
     */
    public void logout(AuthUser user) {
        sessionManager.invalidate(user.side(), user.jti(), user.userId());
    }

    /**
     * C-A1-04 当前用户信息（stats 三口径见 mapper 注释）
     *
     * @param studentId 学员 ID
     * @return 个人资料（含统计卡计算字段）
     */
    public StudentProfileVo profile(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null || student.getDeleted() != null && student.getDeleted() != 0) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }
        long practiceCount = practiceSessionMapper.countSubmittedByStudent(studentId);
        long interviewCount = interviewSessionMapper.countCompletedByStudent(studentId);
        long wrongCount = wrongQuestionMapper.countWeakByStudent(studentId);
        return new StudentProfileVo(
                student.getId(), student.getUsername(), student.getEmail(), student.getAvatarUrl(),
                student.getGender(), student.getStatus(), student.getGuideCompleted(),
                student.getMemoryEnabled(), student.getLastLoginAt(),
                new StudentStatsVo(practiceCount, interviewCount, wrongCount));
    }

    /**
     * C-A1-05 修改个人信息：仅 username/email/gender 三字段（04 契约白名单），
     * 缺省字段不修改；email 空串=解绑（落 null）；username/email 查重排除本人（409 30003）
     *
     * @param studentId 学员 ID
     * @param request 修改请求（三字段均选填）
     * @return 更新后的完整个人资料（同 C-A1-04 结构）
     */
    @Transactional
    public StudentProfileVo updateProfile(Long studentId, UpdateProfileDto request) {
        Student student = studentMapper.selectById(studentId);
        if (student == null || student.getDeleted() != null && student.getDeleted() != 0) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }
        // UpdateWrapper.set 显式更新：updateById 默认 NOT_NULL 策略会漏掉 email 置空（解绑）场景
        UpdateWrapper<Student> update = new UpdateWrapper<>();
        update.eq("id", studentId);
        boolean anyField = false;
        if (request.getUsername() != null) {
            String username = request.getUsername().trim();
            long conflict = studentMapper.selectCount(new QueryWrapper<Student>()
                    .eq("username", username).eq("deleted", 0).ne("id", studentId));
            if (conflict > 0) {
                throw new DuplicateException(AuthMessageConstant.USERNAME_TAKEN);
            }
            update.set("username", username);
            anyField = true;
        }
        if (request.getEmail() != null) {
            String email = request.getEmail().trim();
            if (email.isEmpty()) {
                update.set("email", null);
            } else {
                long conflict = studentMapper.selectCount(new QueryWrapper<Student>()
                        .eq("email", email).eq("deleted", 0).ne("id", studentId));
                if (conflict > 0) {
                    throw new DuplicateException(AuthMessageConstant.EMAIL_TAKEN);
                }
                update.set("email", email);
            }
            anyField = true;
        }
        if (request.getGender() != null) {
            update.set("gender", request.getGender());
            anyField = true;
        }
        if (anyField) {
            studentMapper.update(null, update);
        }
        return profile(studentId);
    }

    /**
     * C-A1-06 上传头像：类型/大小服务端校验（400 20002 指向 file）→ OSS → URL 落 student.avatar_url。
     * 旧头像不强制回收（04 契约明示）；objectName 按 yyyy/MM/uuid.ext 分目录（管理端同款口径）
     *
     * @param studentId 学员 ID
     * @param file 头像文件（JPG/PNG ≤2MB）
     * @return 头像在线 URL
     */
    @Transactional
    public String uploadAvatar(Long studentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileInvalidException(MessageConstant.UPLOAD_FAILED,
                    List.of(new R.FieldErrorItem("file", "请选择要上传的头像文件")));
        }
        String contentType = file.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new FileInvalidException("头像格式仅支持 JPG/PNG",
                    List.of(new R.FieldErrorItem("file", "头像格式仅支持 JPG/PNG")));
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw new FileInvalidException("头像大小不能超过 2MB",
                    List.of(new R.FieldErrorItem("file", "头像大小不能超过 2MB")));
        }
        String ext = "image/png".equals(contentType) ? "png" : "jpg";
        String objectName = "avatar/"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM")) + "/"
                + UUID.randomUUID() + "." + ext;
        String avatarUrl;
        try {
            avatarUrl = aliOssUtil.upload(file.getBytes(), objectName);
        } catch (Exception e) {
            log.error("头像上传 OSS 失败 studentId={} objectName={}", studentId, objectName, e);
            throw new SystemException(MessageConstant.UPLOAD_FAILED);
        }
        Student student = studentMapper.selectById(studentId);
        if (student == null || student.getDeleted() != null && student.getDeleted() != 0) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }
        student.setAvatarUrl(avatarUrl);
        studentMapper.updateById(student);
        return avatarUrl;
    }

    /**
     * C-A1-07 修改密码：原密码校验（10007 指向 old_password）→ 新密码落库，会话保持有效（Q-C）
     *
     * @param studentId 学员 ID
     * @param oldPassword 原密码（校验失败 400 code=10007）
     * @param newPassword 新密码（6~20 位）
     */
    @Transactional
    public void changePassword(Long studentId, String oldPassword, String newPassword) {
        Student student = studentMapper.selectById(studentId);
        if (student == null || student.getDeleted() != null && student.getDeleted() != 0) {
            throw new TokenInvalidException(AuthMessageConstant.TOKEN_INVALID);
        }
        if (!passwordEncoder.matches(oldPassword, student.getPasswordHash())) {
            throw new OldPasswordException(AuthMessageConstant.OLD_PASSWORD_ERROR, List.of(new R.FieldErrorItem("old_password", AuthMessageConstant.FIELD_OLD_PASSWORD)));
        }
        student.setPasswordHash(passwordEncoder.encode(newPassword));
        studentMapper.updateById(student);
    }

    /**
     * 登录态签发（登录/注册共用）
     *
     * @param student 学员实体
     * @return 登录态载荷（登录/注册共用的会话签发结果）
     */
    private StudentLoginVo issueSession(Student student) {
        JwtUtil.IssuedToken issued = jwtService.issue(JwtService.SIDE_STUDENT,
                student.getId(), student.getUsername());
        sessionManager.create(JwtService.SIDE_STUDENT, issued.jti(), student.getId());
        return new StudentLoginVo(issued.token(), issued.expiresInSeconds(),
                StudentBriefVo.of(student));
    }

    /**
     * IP+账号双维度频控（04 §2.6，429 30006，不暴露阈值）
     *
     * @param ip 客户端 IP（频控维度）
     * @param username 登录账号（IP+账号双维度键组成）
     */
    private void rateLimit(String ip, String username) {
        authRateLimiter.check(JwtService.SIDE_STUDENT, ip, username);
    }
}
