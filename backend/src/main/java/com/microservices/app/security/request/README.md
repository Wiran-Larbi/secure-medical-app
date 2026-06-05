# Request DTOs - Validation Summary

This directory contains all validated Request DTOs for the application endpoints.

## Authentication & Authorization Requests

### 1. **LoginRequest**
- **Purpose**: User login
- **Endpoint**: `POST /api/auth/public/signin`
- **Validations**:
  - `username`: Required, 3-20 characters
  - `password`: Required, 6-40 characters

### 2. **SignupRequest**
- **Purpose**: User registration
- **Endpoint**: `POST /api/auth/public/signup`
- **Validations**:
  - `username`: Required, 3-20 characters, alphanumeric + underscore/hyphen
  - `email`: Required, valid email format, max 50 characters
  - `password`: Required, 6-40 characters, must contain digit, lowercase, uppercase, special character
  - `role`: Optional set of roles

### 3. **ForgotPasswordRequest**
- **Purpose**: Request password reset
- **Endpoint**: `POST /api/auth/public/forgot-password`
- **Validations**:
  - `email`: Required, valid email format, max 50 characters

### 4. **ResetPasswordRequest**
- **Purpose**: Reset password with token
- **Endpoint**: `POST /api/auth/public/reset-password`
- **Validations**:
  - `token`: Required, 10-500 characters
  - `newPassword`: Required, 6-40 characters, strong password pattern

### 5. **Verify2FARequest**
- **Purpose**: Verify 2FA code
- **Endpoint**: `POST /api/auth/verify-2fa`
- **Validations**:
  - `code`: Required, 6-digit number (100000-999999)

### 6. **Verify2FALoginRequest**
- **Purpose**: Verify 2FA during login
- **Endpoint**: `POST /api/auth/public/verify-2fa-login`
- **Validations**:
  - `code`: Required, 6-digit number (100000-999999)
  - `token`: Required, 10-1000 characters

## Admin Requests

### 7. **UpdateRoleRequest**
- **Purpose**: Update user role
- **Endpoint**: `PUT /api/admin/role/update`
- **Validations**:
  - `userId`: Required, must be > 0
  - `roleName`: Required, must be ROLE_USER or ROLE_ADMIN

### 8. **UpdateAccountStatusRequest**
- **Purpose**: Update account status (lock, expiry, enabled, credentials expiry)
- **Endpoints**: 
  - `PUT /api/admin/update-lock-status`
  - `PUT /api/admin/update-expiry-status`
  - `PUT /api/admin/update-enabled-status`
  - `PUT /api/admin/update-credentials-expiry-status`
- **Validations**:
  - `userId`: Required, must be > 0
  - `status`: Required, boolean value

### 9. **UpdatePasswordRequest**
- **Purpose**: Admin updates user password
- **Endpoint**: `PUT /api/admin/update-password`
- **Validations**:
  - `userId`: Required, must be > 0
  - `password`: Required, 6-40 characters, strong password pattern

## Note Requests

### 10. **NoteRequest**
- **Purpose**: Create or update note
- **Endpoints**: 
  - `POST /api/notes`
  - `PUT /api/notes/{noteId}`
- **Validations**:
  - `content`: Required, 1-5000 characters

## API Requests

### 11. **ApiDataRequest**
- **Purpose**: Generic API data submission
- **Endpoint**: `POST /api/data`
- **Validations**:
  - `key`: Required, max 100 characters
  - `value`: Required, max 1000 characters
  - `additionalData`: Optional map for flexible data

## Validation Patterns Used

### Password Pattern
```regex
^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=]).*$
```
- At least one digit
- At least one lowercase letter
- At least one uppercase letter
- At least one special character (@#$%^&+=)

### Username Pattern
```regex
^[a-zA-Z0-9_-]+$
```
- Only letters, numbers, underscores, and hyphens

### Role Pattern
```regex
^(ROLE_USER|ROLE_ADMIN)$
```
- Only ROLE_USER or ROLE_ADMIN

## OWASP Top 10 Coverage

These Request DTOs help mitigate:
- **A03: Injection** - Input validation prevents malicious input
- **A04: Insecure Design** - Validation at request layer
- **A08: Software/Data Integrity** - Data integrity through validation
- **A01: Broken Access Control** - Role validation ensures proper access

## Next Steps

Phase 3: Update all controllers to use these Request DTOs with `@Valid` annotation.
