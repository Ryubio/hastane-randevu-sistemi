package com.hastane.service;

import com.hastane.model.Role;
import com.hastane.repository.SettingsRepository;
import com.hastane.strategy.BranchBasedDurationStrategy;
import com.hastane.strategy.DoctorBasedDurationStrategy;
import com.hastane.strategy.DurationMode;
import com.hastane.strategy.FixedDurationStrategy;
import com.hastane.strategy.SlotDurationStrategy;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntFunction;

/** Randevu süresi yöntemi ve varsayılan süre gibi sistem ayarları. */
public class SettingsService {

    public static final String KEY_DURATION_MODE = "slot.duration.mode";
    public static final String KEY_DEFAULT_MINUTES = "slot.duration.default";
    public static final String KEY_MAX_ACTIVE_PER_PATIENT = "patient.max.active";

    /** Her süre yöntemi için stratejiyi varsayılan süreyle oluşturan kayıt tablosu. */
    private static final Map<DurationMode, IntFunction<SlotDurationStrategy>> STRATEGIES = new EnumMap<>(DurationMode.class);

    static {
        STRATEGIES.put(DurationMode.FIXED, FixedDurationStrategy::new);
        STRATEGIES.put(DurationMode.BRANCH, BranchBasedDurationStrategy::new);
        STRATEGIES.put(DurationMode.DOCTOR, DoctorBasedDurationStrategy::new);
    }

    private final SettingsRepository repo;
    private final SessionManager session = SessionManager.getInstance();

    public SettingsService(SettingsRepository repo) {
        this.repo = repo;
    }

    public DurationMode getDurationMode() {
        return repo.get(KEY_DURATION_MODE).map(DurationMode::valueOf).orElse(DurationMode.DOCTOR);
    }

    public int getDefaultMinutes() {
        return repo.get(KEY_DEFAULT_MINUTES).map(Integer::parseInt).orElse(20);
    }

    public int getMaxActivePerPatient() {
        return repo.get(KEY_MAX_ACTIVE_PER_PATIENT).map(Integer::parseInt).orElse(5);
    }

    public void update(DurationMode mode, int defaultMinutes, int maxActivePerPatient) {
        session.requireRole(Role.STAFF);
        Validator.minutes(defaultMinutes, "Varsayılan randevu süresi");
        if (maxActivePerPatient < 1 || maxActivePerPatient > 20) {
            throw new ValidationException("Hasta başına aktif randevu sınırı 1 ile 20 arasında olmalıdır.");
        }
        repo.put(KEY_DURATION_MODE, mode.name());
        repo.put(KEY_DEFAULT_MINUTES, String.valueOf(defaultMinutes));
        repo.put(KEY_MAX_ACTIVE_PER_PATIENT, String.valueOf(maxActivePerPatient));
    }

    /**
     * Ayarlarda seçili yönteme göre uygun Strategy nesnesini üretir.
     * Yöntem → strateji eşlemesi kayıt tablosunda tutulur (UserFactory'deki gibi);
     * yeni bir strateji eklemek için yalnızca buraya bir satır eklemek yeterlidir.
     */
    public SlotDurationStrategy currentStrategy() {
        IntFunction<SlotDurationStrategy> creator = STRATEGIES.get(getDurationMode());
        if (creator == null) {
            throw new IllegalStateException("Tanımsız randevu süresi yöntemi: " + getDurationMode());
        }
        return creator.apply(getDefaultMinutes());
    }
}
