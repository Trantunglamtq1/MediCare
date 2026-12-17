-- Preserve existing visits; only newly inserted bookings require active doctor/assignment/clinic/account.
CREATE TRIGGER appointments_active_doctor_insert BEFORE INSERT ON appointments
WHEN NEW.status IN ('booked','confirmed','checked_in')
BEGIN
    SELECT RAISE(ABORT,'doctor unavailable for new booking') WHERE NOT EXISTS(
        SELECT 1 FROM doctor_shifts s
        JOIN doctor_clinics dc ON dc.id=s.assignment_id
        JOIN doctors d ON d.id=dc.doctor_id
        JOIN users u ON u.id=d.user_id
        JOIN clinics c ON c.id=dc.clinic_id
        WHERE s.id=NEW.shift_id AND d.is_active=1 AND u.status='active' AND dc.is_active=1 AND c.is_active=1
    );
END;
