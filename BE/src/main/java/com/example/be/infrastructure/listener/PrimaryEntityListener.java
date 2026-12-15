package com.example.be.infrastructure.listener;

import com.example.be.core.common.base.AuditEntity;
import com.example.be.core.common.base.PrimaryEntity;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.utils.HelperUtils;
import com.example.be.utils.CodeUtils;
import jakarta.persistence.PrePersist;
import java.lang.reflect.Field;

public class PrimaryEntityListener {

    @PrePersist
    public void prePersist(Object entity) {
        if (entity instanceof PrimaryEntity primaryEntity) {
            // Set ID if empty
            if (primaryEntity.getId() == null || primaryEntity.getId().isEmpty()) {
                primaryEntity.setId(HelperUtils.generateUUID());
            }
            // Set Status if empty
            if (primaryEntity.getTrangThai() == null) {
                primaryEntity.setTrangThai(TrangThai.DANG_HOAT_DONG);
            }
            // Set Created Time if empty
            if (primaryEntity.getNgayTao() == null) {
                primaryEntity.setNgayTao(System.currentTimeMillis());
            }
            // Set Ma if empty (via reflection if field exists)
            setMaIfEmpty(entity);
        } else if (entity instanceof AuditEntity auditEntity && auditEntity.getNgayTao() == null) {
            auditEntity.setNgayTao(System.currentTimeMillis());
        }
    }

    private void setMaIfEmpty(Object entity) {
        try {
            Field maField = null;
            Class<?> currentClass = entity.getClass();
            while (currentClass != null && currentClass != Object.class && maField == null) {
                for (Field field : currentClass.getDeclaredFields()) {
                    String name = field.getName();
                    if (name.equals("ma") || (name.startsWith("ma") && !name.equals("matKhau"))) {
                        maField = field;
                        break;
                    }
                }
                currentClass = currentClass.getSuperclass();
            }

            if (maField != null) {
                maField.setAccessible(true);
                Object value = maField.get(entity);
                if (value == null || value.toString().isEmpty()) {
                    maField.set(entity, CodeUtils.generateRandom(entity.getClass()));
                }
            }
        } catch (Exception e) {
            // Reflection error, log or ignore.
        }
    }
}
