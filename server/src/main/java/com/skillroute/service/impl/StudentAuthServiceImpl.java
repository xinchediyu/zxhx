package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.exception.BizException;
import com.skillroute.constant.ErrorCode;
import com.skillroute.domain.entity.R;
import com.skillroute.domain.entity.Student;
import com.skillroute.mapper.InterviewSessionMapper;
import com.skillroute.mapper.PracticeSessionMapper;
import com.skillroute.mapper.StudentMapper;
import com.skillroute.mapper.WrongQuestionMapper;
import com.skillroute.redis.AuthRateLimiter;
import com.skillroute.redis.LoginLockService;
import com.skillroute.redis.SessionService;
import com.skillroute.security.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.utils.JwtUtil;
import com.skillroute.service.StudentAuthService;
import com.skillroute.domain.dto.LoginRequest;
import com.skillroute.domain.dto.RegisterRequest;
import com.skillroute.domain.dto.StudentLoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * A1 账号与认证（C 端）：注册 / 登录 / 登出 / 当前用户 / 修改密码。
 * X2 批 1：连错 5 次锁 5 分钟（423 10004）、IP+账号双频控（429 30006）。
 */
@Service
@RequiredArgsConstructor
public class StudentAuthServiceImpl implements StudentAuthService {

    private final StudentMapper studentMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final InterviewSessionMapper interviewSessionMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final PasswordEncoder passwordEncoder;
    private final LoginLockService loginLockService;
    private final AuthRateLimiter authRateLimiter;

    /**
     * C-A1-01 注册：唯一校验 → 加盐哈希 → 注册即登录（201）
     *
     * @param request 注册请求体
     * @param ip 客户端 IP（频控维度）
     * @return 登录态载荷（注册即登录）
     */
    @Transactional
    public StudentLoginResponse register(RegisterRequest request, String ip) {
        rateLimit(ip, request.username());

        if (!Boolean.TRUE.equals(request.agreed())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "参数校验失败",
                    List.of(new R.FieldErrorItem("agreed", "须阅读并同意用户协议")));
        }
        long activeCount = studentMapper.selectCount(new QueryWrapper<Student>()
                .eq("username", request.username()).eq("deleted", 0));
        if (activeCount > 0) {
            throw new BizException(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, "用户名已被占用");
        }
        String email = request.email() == null || request.email().isBlank() ? null : request.email().trim();
        if (email != null) {
            long emailCount = studentMapper.selectCount(new QueryWrapper<Student>()
                    .eq("email", email).eq("deleted", 0));
            if (emailCount > 0) {
                throw new BizException(ErrorCode.DUPLICATE, HttpStatus.CONFLICT, "邮箱已被占用");
            }
        }

        Student student = new Student();
        student.setUsername(request.username().trim());
        student.setPasswordHash(passwordEncoder.encode(request.password()));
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
    public StudentLoginResponse login(LoginRequest request, String ip) {
        rateLimit(ip, request.username());
        loginLockService.checkLocked(JwtService.SIDE_STUDENT, request.username());

        Student student = studentMapper.selectOne(new QueryWrapper<Student>()
                .eq("username", request.username())
                .eq("deleted", 0));
        if (student == null || !passwordEncoder.matches(request.password(), student.getPasswordHash())) {
            loginLockService.recordFailure(JwtService.SIDE_STUDENT, request.username());
            // 统一提示不区分（防枚举，04 C-A1-02）
            throw new BizException(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }
        if ("disabled".equals(student.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, "账号已禁用");
        }

        loginLockService.reset(JwtService.SIDE_STUDENT, request.username());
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
        sessionService.invalidate(user.side(), user.jti(), user.userId());
    }

    /**
     * C-A1-04 当前用户信息（stats 三口径见 mapper 注释）
     *
     * @param studentId 学员 ID
     * @return 个人资料（含统计卡计算字段）
     */
    public StudentLoginResponse.Profile profile(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null || student.getDeleted() != null && student.getDeleted() != 0) {
            throw new BizException(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, "token 无效或已过期");
        }
        long practiceCount = practiceSessionMapper.countSubmittedByStudent(studentId);
        long interviewCount = interviewSessionMapper.countCompletedByStudent(studentId);
        long wrongCount = wrongQuestionMapper.countWeakByStudent(studentId);
        return new StudentLoginResponse.Profile(
                student.getId(), student.getUsername(), student.getEmail(), student.getAvatarUrl(),
                student.getGender(), student.getStatus(), student.getGuideCompleted(),
                student.getMemoryEnabled(), student.getLastLoginAt(),
                new StudentLoginResponse.Profile.Stats(practiceCount, interviewCount, wrongCount));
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
            throw new BizException(ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED, "token 无效或已过期");
        }
        if (!passwordEncoder.matches(oldPassword, student.getPasswordHash())) {
            throw new BizException(ErrorCode.OLD_PASSWORD_ERROR, HttpStatus.BAD_REQUEST, "原密码错误",
                    List.of(new R.FieldErrorItem("old_password", "原密码错误")));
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
    private StudentLoginResponse issueSession(Student student) {
        JwtUtil.IssuedToken issued = jwtService.issue(JwtService.SIDE_STUDENT,
                student.getId(), student.getUsername());
        sessionService.create(JwtService.SIDE_STUDENT, issued.jti(), student.getId());
        return new StudentLoginResponse(issued.token(), issued.expiresInSeconds(),
                StudentLoginResponse.StudentBrief.of(student));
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
