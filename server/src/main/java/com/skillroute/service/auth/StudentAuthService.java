package com.skillroute.service.auth;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.common.BizException;
import com.skillroute.common.ErrorCode;
import com.skillroute.infrastructure.entity.Student;
import com.skillroute.infrastructure.mapper.InterviewSessionMapper;
import com.skillroute.infrastructure.mapper.PracticeSessionMapper;
import com.skillroute.infrastructure.mapper.StudentMapper;
import com.skillroute.infrastructure.mapper.WrongQuestionMapper;
import com.skillroute.infrastructure.redis.SessionService;
import com.skillroute.security.AuthUser;
import com.skillroute.security.JwtService;
import com.skillroute.service.auth.dto.LoginRequest;
import com.skillroute.service.auth.dto.StudentLoginResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * A1 账号与认证（C 端）骨架最小闭环（04 C-A1-02/03/04）。
 * 登录失败锁定（5次/5分钟 423）、IP+账号双频控（429）等完整安全矩阵属阶段 2 批 1（X2）。
 */
@Service
public class StudentAuthService {

    private final StudentMapper studentMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final InterviewSessionMapper interviewSessionMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final PasswordEncoder passwordEncoder;

    public StudentAuthService(StudentMapper studentMapper,
                              PracticeSessionMapper practiceSessionMapper,
                              InterviewSessionMapper interviewSessionMapper,
                              WrongQuestionMapper wrongQuestionMapper,
                              JwtService jwtService,
                              SessionService sessionService,
                              PasswordEncoder passwordEncoder) {
        this.studentMapper = studentMapper;
        this.practiceSessionMapper = practiceSessionMapper;
        this.interviewSessionMapper = interviewSessionMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.jwtService = jwtService;
        this.sessionService = sessionService;
        this.passwordEncoder = passwordEncoder;
    }

    /** C-A1-02 登录：密码校验 → 签发学员端 JWT → Redis 会话 */
    @Transactional
    public StudentLoginResponse login(LoginRequest request) {
        Student student = studentMapper.selectOne(new QueryWrapper<Student>()
                .eq("username", request.username())
                .eq("deleted", 0));
        if (student == null || !passwordEncoder.matches(request.password(), student.getPasswordHash())) {
            // 统一提示不区分（防枚举，04 C-A1-02）
            throw new BizException(ErrorCode.CREDENTIALS_ERROR, HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }
        if ("disabled".equals(student.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, HttpStatus.FORBIDDEN, "账号已禁用");
        }

        student.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        studentMapper.updateById(student);

        JwtService.IssuedToken issued = jwtService.issue(JwtService.SIDE_STUDENT,
                student.getId(), student.getUsername());
        sessionService.create(JwtService.SIDE_STUDENT, issued.jti(), student.getId());

        return new StudentLoginResponse(issued.token(), issued.expiresInSeconds(),
                StudentLoginResponse.StudentBrief.of(student));
    }

    /** C-A1-03 登出：删除会话（重复登出幂等成功，04 C-A1-03） */
    public void logout(AuthUser user) {
        sessionService.invalidate(user.side(), user.jti());
    }

    /** C-A1-04 当前用户信息（stats 三口径见 mapper 注释） */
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
}
