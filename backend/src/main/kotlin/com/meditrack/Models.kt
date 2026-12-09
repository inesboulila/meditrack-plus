package com.meditrack

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.persistence.*
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.repository.NoRepositoryBean
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Entity @Table(name = "users")
class User(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0,
    @Column(unique = true) var email: String = "",
    @Column(name = "password_hash") var passwordHash: String = "",
    @Column(name = "full_name") var fullName: String = "",
)

@Entity @Table(name = "appointments")
class Appointment(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0,
    @JsonIgnore @Column(name = "user_id") var userId: Long = 0,
    var title: String = "",
    var doctor: String? = null,
    var location: String? = null,
    var notes: String? = null,
    @Column(name = "scheduled_at") var scheduledAt: LocalDateTime = LocalDateTime.now(),
)

@Entity @Table(name = "medications")
class Medication(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0,
    @JsonIgnore @Column(name = "user_id") var userId: Long = 0,
    var name: String = "",
    var dosage: String? = null,
    var notes: String? = null,
    @Column(name = "time_of_day") var timeOfDay: LocalTime = LocalTime.of(8, 0),
    @Column(name = "start_date") var startDate: LocalDate = LocalDate.now(),
    @Column(name = "end_date") var endDate: LocalDate? = null,
    var active: Boolean = true,
)

enum class RecordType { WEIGHT, HEIGHT, GLUCOSE }

@Entity @Table(name = "health_records")
class HealthRecord(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long = 0,
    @JsonIgnore @Column(name = "user_id") var userId: Long = 0,
    @Enumerated(EnumType.STRING) var type: RecordType = RecordType.WEIGHT,
    var value: Double = 0.0,
    var unit: String = "",
    @Column(name = "recorded_at") var recordedAt: LocalDateTime = LocalDateTime.now(),
    var note: String? = null,
)

@NoRepositoryBean
interface OwnedRepo<T> : JpaRepository<T, Long> {
    fun findByIdAndUserId(id: Long, userId: Long): T?
}

interface UserRepo : JpaRepository<User, Long> {
    fun findByEmail(email: String): User?
    fun existsByEmail(email: String): Boolean
}
interface AppointmentRepo : OwnedRepo<Appointment> {
    fun findByUserIdOrderByScheduledAtAsc(userId: Long): List<Appointment>
}
interface MedicationRepo : OwnedRepo<Medication> {
    fun findByUserIdOrderByTimeOfDayAsc(userId: Long): List<Medication>
}
interface HealthRecordRepo : OwnedRepo<HealthRecord> {
    fun findByUserIdOrderByRecordedAtAsc(userId: Long): List<HealthRecord>
    fun findByUserIdAndTypeOrderByRecordedAtAsc(userId: Long, type: RecordType): List<HealthRecord>
}

data class RegisterReq(
    @field:Email val email: String,
    @field:Size(min = 6, message = "Password must be at least 6 characters") val password: String,
    @field:NotBlank val fullName: String,
)
data class LoginReq(val email: String, val password: String)
data class AuthRes(val token: String, val fullName: String)
