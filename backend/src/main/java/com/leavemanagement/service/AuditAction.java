package com.leavemanagement.service;

public final class AuditAction {
    public static final String SETUP_COMPLETED = "SETUP_COMPLETED";
    public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";
    public static final String LOGIN_FAILED = "LOGIN_FAILED";
    public static final String LOGIN_BLOCKED = "LOGIN_BLOCKED";
    public static final String LOGIN_PORTAL_MISMATCH = "LOGIN_PORTAL_MISMATCH";
    public static final String LOGOUT = "LOGOUT";
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
    public static final String PASSWORD_CHANGE_FAILED = "PASSWORD_CHANGE_FAILED";
    public static final String PASSWORD_RESET = "PASSWORD_RESET";
    public static final String COMPANY_SIGNUP = "COMPANY_SIGNUP";
    public static final String COMPANY_CREATED = "COMPANY_CREATED";
    public static final String COMPANY_SUSPENDED = "COMPANY_SUSPENDED";
    public static final String COMPANY_ACTIVATED = "COMPANY_ACTIVATED";
    public static final String SUPER_ADMIN_CREATED = "SUPER_ADMIN_CREATED";
    public static final String EMPLOYEE_CREATED = "EMPLOYEE_CREATED";
    public static final String EMPLOYEE_UPDATED = "EMPLOYEE_UPDATED";
    public static final String EMPLOYEE_DELETED = "EMPLOYEE_DELETED";
    public static final String EMPLOYEE_DEACTIVATED = "EMPLOYEE_DEACTIVATED";
    public static final String EMPLOYEE_REACTIVATED = "EMPLOYEE_REACTIVATED";
    public static final String DEPARTMENT_CREATED = "DEPARTMENT_CREATED";
    public static final String DEPARTMENT_DELETED = "DEPARTMENT_DELETED";

    private AuditAction() {
    }
}
