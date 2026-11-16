package com.beautysalon.service;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.ProcedureType;
import com.beautysalon.entity.Staff;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class MasterSyncService {

    private final MasterRepository masters;
    private final ProcedureTypeRepository types;

    public MasterSyncService(MasterRepository masters, ProcedureTypeRepository types) {
        this.masters = masters;
        this.types = types;
    }

    public Optional<Master> findByStaff(Long staffId) {
        return masters.findByStaffId(staffId);
    }

    public List<String> procedureTypeNames() {
        return types.findAll().stream().map(ProcedureType::getName).toList();
    }

    // Создаёт или обновляет мастера по сотруднику.
    // Сотрудник — источник ФИО, телефона, оклада, даты найма и активности.
    public void sync(Staff s, boolean asMaster, String specialization) {
        if (!asMaster) {
            masters.findByStaffId(s.getId()).ifPresent(m -> {
                m.setActive(false);
                masters.save(m);
            });
            return;
        }
        Master m = masters.findByStaffId(s.getId()).orElseGet(Master::new);
        m.setStaffId(s.getId());
        m.setFullName(s.getFullName());
        m.setPhone(s.getPhone().replaceAll("[\\s()\\-]", ""));
        m.setHiredDate(s.getHiredDate());
        m.setBaseSalary(s.getBaseSalary());
        m.setSpecialization(specialization.trim());
        m.setActive(s.getActive());
        ensureProcedureType(m.getSpecialization());
        masters.save(m);
    }

    // если типа процедуры с таким названием ещё нет, создаём его со ставкой 15 %
    public void ensureProcedureType(String name) {
        if (types.findByName(name).isEmpty()) {
            ProcedureType t = new ProcedureType();
            t.setName(name.trim());
            t.setPercentRate(new BigDecimal("15.00"));
            types.save(t);
        }
    }
}