package com.attendpro.service;

import com.attendpro.dto.AdminDtos.*;
import com.attendpro.dto.AuthDtos.UserSummary;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.Role;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.AuditLogRepository;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.security.UserPrincipal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final InstitutionRepository institutionRepository;
    private final DepartmentRepository departmentRepository;
    private final FacultyRepository facultyRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditLogService auditLogService;

    public AdminService(
        UserRepository userRepository,
        InstitutionRepository institutionRepository,
        DepartmentRepository departmentRepository,
        FacultyRepository facultyRepository,
        AuditLogRepository auditLogRepository,
        PasswordEncoder passwordEncoder,
        AuthService authService,
        AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.institutionRepository = institutionRepository;
        this.departmentRepository = departmentRepository;
        this.facultyRepository = facultyRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listUsers(Long institutionId) {
        return userRepository.findByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(authService::toUserSummary)
            .toList();
    }

    @Transactional
    public UserSummary createUser(UserPrincipal actor, CreateUserRequest req) {
        Institution inst = institutionRepository.findById(actor.getInstitutionId())
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        if (userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(req.username().trim(), req.email().trim()).isPresent()) {
            throw ApiException.conflict("USER_EXISTS", "Username or email already registered");
        }

        User user = new User();
        user.setInstitution(inst);
        user.setUsername(req.username().trim().toLowerCase());
        user.setEmail(req.email().trim().toLowerCase());
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        user.setRole(req.role());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setActive(true);
        User saved = userRepository.save(user);

        if (req.role() == Role.FACULTY) {
            Department dept = req.departmentId() != null
                ? departmentRepository.findById(req.departmentId()).orElseThrow()
                : departmentRepository.findByInstitutionIdAndActiveTrue(inst.getId()).stream().findFirst().orElseThrow();
            Faculty f = new Faculty();
            f.setInstitution(inst);
            f.setUser(saved);
            f.setDepartment(dept);
            f.setEmployeeCode(req.employeeCode() != null && !req.employeeCode().isBlank() ? req.employeeCode().trim() : "FAC-" + saved.getId());
            f.setDesignation(req.designation() != null && !req.designation().isBlank() ? req.designation().trim() : "Assistant Professor");
            f.setActive(true);
            facultyRepository.save(f);
        }

        User actorUser = userRepository.findById(actor.getUserId()).orElse(null);
        auditLogService.record(inst, actorUser, actor.getRole().name(), "USER_CREATED", "USER", saved.getId(),
            "User created with role " + req.role(), null, saved.getUsername(), null);
        return authService.toUserSummary(saved);
    }

    @Transactional
    public UserSummary updateUserRoleStatus(UserPrincipal actor, Long targetUserId, UpdateUserRoleStatusRequest req) {
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        if (target.getId().equals(actor.getUserId()) && !req.active()) {
            throw ApiException.badRequest("SELF_DEACTIVATE", "Admin cannot deactivate their own active session");
        }
        String prev = "role=" + target.getRole() + ",active=" + target.isActive();
        target.setRole(req.role());
        target.setActive(req.active());
        User saved = userRepository.save(target);

        User actorUser = userRepository.findById(actor.getUserId()).orElse(null);
        auditLogService.record(target.getInstitution(), actorUser, actor.getRole().name(),
            "USER_UPDATED", "USER", saved.getId(), req.reason(),
            prev, "role=" + saved.getRole() + ",active=" + saved.isActive(), null);
        return authService.toUserSummary(saved);
    }

    @Transactional(readOnly = true)
    public InstitutionPolicyResponse getPolicy(Long institutionId) {
        Institution inst = institutionRepository.findById(institutionId)
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        return toPolicyResponse(inst);
    }

    @Transactional
    public InstitutionPolicyResponse updatePolicy(UserPrincipal actor, UpdateInstitutionPolicyRequest req) {
        Institution inst = institutionRepository.findById(actor.getInstitutionId())
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        ZoneId.of(req.timezone());
        LocalTime.parse(req.lockTime());
        Pattern.compile(req.barcodeRegex());

        inst.setName(req.name().trim());
        inst.setTimezone(req.timezone().trim());
        inst.setLockTime(req.lockTime().trim());
        inst.setMinAttendancePercentage(req.minAttendancePercentage());
        inst.setBarcodeRegex(req.barcodeRegex().trim());
        inst.setAutoCountEventAsPresent(req.autoCountEventAsPresent());
        inst.setAllowCrEventSubmission(req.allowCrEventSubmission());
        inst.setMidnightSpanningPolicy(req.midnightSpanningPolicy());

        Institution saved = institutionRepository.save(inst);
        User actorUser = userRepository.findById(actor.getUserId()).orElse(null);
        auditLogService.record(inst, actorUser, actor.getRole().name(),
            "POLICY_UPDATED", "INSTITUTION", inst.getId(), "Institutional policy updated",
            null, "threshold=" + saved.getMinAttendancePercentage() + ",tz=" + saved.getTimezone(), null);
        return toPolicyResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(Long institutionId, int page, int size) {
        return auditLogRepository.findByInstitutionIdOrderByCreatedAtDesc(institutionId, PageRequest.of(page, size))
            .map(a -> new AuditLogResponse(
                a.getId(),
                a.getActorUser() != null ? a.getActorUser().getFullName() : "System",
                a.getActorRole(),
                a.getActionType(),
                a.getEntityType(),
                a.getEntityId(),
                a.getReason(),
                a.getPreviousState(),
                a.getNewState(),
                a.getIpAddress(),
                a.getCreatedAt()
            ));
    }

    private InstitutionPolicyResponse toPolicyResponse(Institution i) {
        return new InstitutionPolicyResponse(
            i.getId(), i.getCode(), i.getName(), i.getShortName(), i.getTimezone(),
            i.getLockTime(), i.getMinAttendancePercentage(), i.getBarcodeRegex(),
            i.isAutoCountEventAsPresent(), i.isAllowCrEventSubmission(), i.getMidnightSpanningPolicy()
        );
    }
}
