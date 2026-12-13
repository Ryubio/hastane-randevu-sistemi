package com.hastane.service;

import com.hastane.model.Branch;
import com.hastane.model.Polyclinic;
import com.hastane.model.Role;
import com.hastane.repository.BranchRepository;
import com.hastane.repository.DoctorRepository;
import com.hastane.repository.PolyclinicRepository;

import java.util.List;

/** Branş ve poliklinik tanımları (personel yönetir, herkes listeler). */
public class BranchService {

    private final BranchRepository branches;
    private final PolyclinicRepository polyclinics;
    private final DoctorRepository doctors;
    private final SessionManager session = SessionManager.getInstance();

    public BranchService(BranchRepository branches, PolyclinicRepository polyclinics, DoctorRepository doctors) {
        this.branches = branches;
        this.polyclinics = polyclinics;
        this.doctors = doctors;
    }

    public List<Branch> listBranches() {
        return branches.findAll();
    }

    public Branch getBranch(int id) {
        return branches.findById(id).orElseThrow(() -> new ValidationException("Branş bulunamadı."));
    }

    public Branch saveBranch(Branch b) {
        session.requireRole(Role.STAFF);
        b.setName(Validator.required(b.getName(), "Branş adı"));
        if (b.getSlotMinutes() != null) {
            Validator.minutes(b.getSlotMinutes(), "Branş randevu süresi");
        }
        if (branches.nameExists(b.getName(), b.getId())) {
            throw new ValidationException("Bu isimde bir branş zaten var.");
        }
        return branches.save(b);
    }

    public void deleteBranch(int id) {
        session.requireRole(Role.STAFF);
        if (doctors.countByBranch(id) > 0) {
            throw new ValidationException("Bu branşa bağlı doktorlar olduğu için silinemez.");
        }
        if (polyclinics.countByBranch(id) > 0) {
            throw new ValidationException("Önce bu branşa ait poliklinikleri silmelisiniz.");
        }
        branches.delete(id);
    }

    public List<Polyclinic> listPolyclinics() {
        return polyclinics.findAll();
    }

    public List<Polyclinic> listPolyclinics(int branchId) {
        return polyclinics.findByBranch(branchId);
    }

    public Polyclinic savePolyclinic(Polyclinic p) {
        session.requireRole(Role.STAFF);
        p.setName(Validator.required(p.getName(), "Poliklinik adı"));
        if (p.getBranchId() == null) {
            throw new ValidationException("Poliklinik için branş seçmelisiniz.");
        }
        if (polyclinics.nameExists(p.getName(), p.getBranchId(), p.getId())) {
            throw new ValidationException("Bu branşta aynı isimde bir poliklinik zaten var.");
        }
        return polyclinics.save(p);
    }

    public void deletePolyclinic(int id) {
        session.requireRole(Role.STAFF);
        if (doctors.countByPolyclinic(id) > 0) {
            throw new ValidationException("Bu polikliniğe atanmış doktorlar olduğu için silinemez.");
        }
        polyclinics.delete(id);
    }
}
