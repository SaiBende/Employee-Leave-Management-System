package com.leavemanagement.service;

import com.leavemanagement.dto.*;
import com.leavemanagement.entity.Company;
import com.leavemanagement.entity.Department;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.enums.Role;
import com.leavemanagement.repository.CompanyRepository;
import com.leavemanagement.repository.DepartmentRepository;
import com.leavemanagement.repository.EmployeeRepository;
import com.leavemanagement.repository.LeaveRepository;
import com.leavemanagement.security.PasswordGenerator;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class CompanyService {

    private static final List<String> DEFAULT_DEPARTMENTS = List.of(
        "General",
        "Engineering",
        "Human Resources",
        "Marketing",
        "Finance",
        "Operations"
    );

    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRepository leaveRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final PasswordEncoder passwordEncoder;

    public CompanyService(CompanyRepository companyRepository,
                          EmployeeRepository employeeRepository,
                          DepartmentRepository departmentRepository,
                          LeaveRepository leaveRepository,
                          LeaveBalanceService leaveBalanceService,
                          PasswordEncoder passwordEncoder) {
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveRepository = leaveRepository;
        this.leaveBalanceService = leaveBalanceService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public synchronized CompanySignupResponse signupCompany(CompanySignupRequest request) {
        if (!employeeRepository.existsByRole(Role.SUPER_ADMIN)) {
            throw new IllegalStateException(
                "Platform setup is not complete. Ask the platform administrator to initialize the system.");
        }

        Company company = createCompanyWithAdmin(
            request.getCompanyName(),
            request.getName(),
            request.getEmail(),
            request.getPassword(),
            false
        );

        return CompanySignupResponse.builder()
            .companyId(company.getId())
            .companyName(company.getName())
            .adminEmail(normalizeEmail(request.getEmail()))
            .build();
    }

    @Transactional
    public synchronized CompanyResponse createCompany(CreateCompanyRequest request) {
        Company company = createCompanyWithAdmin(
            request.getCompanyName(),
            request.getAdminName(),
            request.getAdminEmail(),
            request.getAdminPassword(),
            true
        );
        return toResponse(company);
    }

    private Company createCompanyWithAdmin(String companyName,
                                           String adminName,
                                           String adminEmail,
                                           String adminPassword,
                                           boolean temporaryPassword) {
        String email = normalizeEmail(adminEmail);
        if (employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        Company company = companyRepository.save(Company.builder()
            .name(companyName.trim())
            .slug(nextAvailableSlug(companyName))
            .active(true)
            .build());

        Department general = null;
        for (String departmentName : DEFAULT_DEPARTMENTS) {
            Department department = departmentRepository.save(Department.builder()
                .name(departmentName)
                .company(company)
                .build());
            if (general == null) {
                general = department;
            }
        }

        Employee admin = employeeRepository.save(Employee.builder()
            .name(adminName.trim())
            .email(email)
            .password(passwordEncoder.encode(adminPassword))
            .company(company)
            .department(general)
            .role(Role.ADMIN)
            .mustChangePassword(temporaryPassword)
            .build());

        leaveBalanceService.initializeDefaults(admin);
        return company;
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> getAllCompanies() {
        return companyRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompany(Long id) {
        Company company = companyRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        return toResponse(company);
    }

    @Transactional
    public CompanyResponse updateStatus(Long id, boolean active) {
        Company company = companyRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        company.setActive(active);
        return toResponse(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public PlatformDashboardResponse getDashboard() {
        return PlatformDashboardResponse.builder()
            .totalCompanies(companyRepository.count())
            .activeCompanies(companyRepository.countByActiveTrue())
            .totalEmployees(employeeRepository.countByRoleNotAndDeletedAtIsNull(Role.SUPER_ADMIN))
            .totalLeaves(leaveRepository.count())
            .build();
    }

    @Transactional(readOnly = true)
    public List<SuperAdminResponse> getSuperAdmins() {
        return employeeRepository.findByRole(Role.SUPER_ADMIN).stream()
            .sorted(java.util.Comparator.comparing(Employee::getName))
            .map(admin -> SuperAdminResponse.builder()
                .id(admin.getId())
                .name(admin.getName())
                .email(admin.getEmail())
                .createdAt(admin.getCreatedAt())
                .build())
            .toList();
    }

    @Transactional
    public SuperAdminResponse createSuperAdmin(CreateSuperAdminRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        Employee admin = employeeRepository.save(Employee.builder()
            .name(request.getName().trim())
            .email(email)
            .password(passwordEncoder.encode(request.getPassword()))
            .role(Role.SUPER_ADMIN)
            .company(null)
            .department(null)
            .mustChangePassword(true)
            .build());

        return SuperAdminResponse.builder()
            .id(admin.getId())
            .name(admin.getName())
            .email(admin.getEmail())
            .createdAt(admin.getCreatedAt())
            .build();
    }

    @Transactional
    public ResetPasswordResponse resetCompanyAdminPassword(Long companyId) {
        Company company = companyRepository.findById(companyId)
            .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        Employee admin = employeeRepository
            .findFirstByCompanyIdAndRoleAndDeletedAtIsNull(companyId, Role.ADMIN)
            .orElseThrow(() -> new IllegalStateException("Company has no admin account"));

        String temporaryPassword = PasswordGenerator.temporaryPassword();
        admin.setPassword(passwordEncoder.encode(temporaryPassword));
        admin.setMustChangePassword(true);
        admin.bumpTokenVersion();
        employeeRepository.save(admin);

        return ResetPasswordResponse.builder()
            .userId(admin.getId())
            .name(admin.getName())
            .email(admin.getEmail())
            .temporaryPassword(temporaryPassword)
            .mustChangePassword(true)
            .build();
    }

    private CompanyResponse toResponse(Company company) {
        Employee admin = employeeRepository
            .findFirstByCompanyIdAndRoleAndDeletedAtIsNull(company.getId(), Role.ADMIN)
            .orElse(null);

        return CompanyResponse.builder()
            .id(company.getId())
            .name(company.getName())
            .slug(company.getSlug())
            .active(company.isActive())
            .adminName(admin != null ? admin.getName() : null)
            .adminEmail(admin != null ? admin.getEmail() : null)
            .employeeCount(employeeRepository.countByCompanyIdAndDeletedAtIsNull(company.getId()))
            .departmentCount(departmentRepository.countByCompanyId(company.getId()))
            .createdAt(company.getCreatedAt())
            .build();
    }

    private String nextAvailableSlug(String companyName) {
        String base = slugify(companyName);
        String candidate = base;
        int suffix = 2;
        while (companyRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    private String slugify(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-|-$)", "");

        return normalized.isBlank() ? "company" : normalized;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
