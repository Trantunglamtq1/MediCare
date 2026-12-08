-- Existing clinical history is preserved. New active bookings require an active linked patient account.
-- Legacy patient profiles without a user account remain bookable until account linking is available.
CREATE TRIGGER appointments_active_patient_insert BEFORE INSERT ON appointments
WHEN NEW.status IN ('booked','confirmed','checked_in')
BEGIN
    SELECT RAISE(ABORT,'patient account disabled for new booking') WHERE EXISTS(
        SELECT 1 FROM patients p JOIN users u ON u.id=p.user_id
        WHERE p.id=NEW.patient_id AND u.status!='active'
    );
END;
