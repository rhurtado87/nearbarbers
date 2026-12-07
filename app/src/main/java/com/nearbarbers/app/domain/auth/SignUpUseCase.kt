package com.nearbarbers.app.domain.auth

class SignUpUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        role: UserRole,
        fullName: String,
        publicIdName: String
    ): Result<String> {
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email and password cannot be empty"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        if (fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name cannot be empty"))
        }
        if (!publicIdName.matches(Regex("^[a-z0-9_]{1,8}$"))) {
            return Result.failure(
                IllegalArgumentException("Public ID name must be 1–8 lowercase letters, numbers, or underscores")
            )
        }
        if (role != UserRole.CLIENT && role != UserRole.BARBER) {
            return Result.failure(IllegalArgumentException("Choose a client or barber account"))
        }
        return authRepository.signUpWithEmail(email.trim(), password, role, fullName.trim(), publicIdName)
    }
}
