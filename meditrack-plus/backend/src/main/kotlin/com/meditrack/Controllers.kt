package com.meditrack

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

private fun uid() = SecurityContextHolder.getContext().authentication.principal as Long
private fun notFound() = ResponseStatusException(HttpStatus.NOT_FOUND)

@RestController @RequestMapping("/api/auth")
class AuthController(
    private val users: UserRepo,
    private val encoder: PasswordEncoder,
    private val jwt: JwtService,
) {
    @PostMapping("/register")
    fun register(@Valid @RequestBody r: RegisterReq): AuthRes {
        val email = r.email.trim().lowercase()
        if (users.existsByEmail(email)) throw ResponseStatusException(HttpStatus.CONFLICT, "Email already registered")
        val u = users.save(User(email = email, passwordHash = encoder.encode(r.password), fullName = r.fullName.trim()))
        return AuthRes(jwt.generate(u.id), u.fullName)
    }

    @PostMapping("/login")
    fun login(@RequestBody r: LoginReq): AuthRes {
        val u = users.findByEmail(r.email.trim().lowercase())
        if (u == null || !encoder.matches(r.password, u.passwordHash))
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials")
        return AuthRes(jwt.generate(u.id), u.fullName)
    }
}

@RestController @RequestMapping("/api/appointments")
class AppointmentController(private val repo: AppointmentRepo) {
    @GetMapping fun list() = repo.findByUserIdOrderByScheduledAtAsc(uid())

    @PostMapping fun create(@RequestBody a: Appointment) = repo.save(a.apply { id = 0; userId = uid() })

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @RequestBody a: Appointment): Appointment {
        repo.findByIdAndUserId(id, uid()) ?: throw notFound()
        return repo.save(a.apply { this.id = id; userId = uid() })
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long) = repo.delete(repo.findByIdAndUserId(id, uid()) ?: throw notFound())
}

@RestController @RequestMapping("/api/medications")
class MedicationController(private val repo: MedicationRepo) {
    @GetMapping fun list() = repo.findByUserIdOrderByTimeOfDayAsc(uid())

    @PostMapping fun create(@RequestBody m: Medication) = repo.save(m.apply { id = 0; userId = uid() })

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @RequestBody m: Medication): Medication {
        repo.findByIdAndUserId(id, uid()) ?: throw notFound()
        return repo.save(m.apply { this.id = id; userId = uid() })
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long) = repo.delete(repo.findByIdAndUserId(id, uid()) ?: throw notFound())
}

@RestController @RequestMapping("/api/records")
class HealthRecordController(private val repo: HealthRecordRepo) {
    @GetMapping
    fun list(@RequestParam(required = false) type: RecordType?) =
        if (type == null) repo.findByUserIdOrderByRecordedAtAsc(uid())
        else repo.findByUserIdAndTypeOrderByRecordedAtAsc(uid(), type)

    @PostMapping fun create(@RequestBody r: HealthRecord) = repo.save(r.apply { id = 0; userId = uid() })

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long) = repo.delete(repo.findByIdAndUserId(id, uid()) ?: throw notFound())
}
