package com.megagym.employee;

import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.user.AppUser;
import com.megagym.user.Role;
import com.megagym.user.UserRepository;

/**
 * Los empleados, administrados por el dueño (sección 5.9 de CLAUDE.md). Busca siempre por rol EMPLOYEE:
 * desde acá no se puede tocar al dueño ni crear otro.
 */
@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final UserRepository repository;

    public EmployeeService(UserRepository repository) {
        this.repository = repository;
    }

    /** Primero los que esperan aprobación. Los que ya no tienen acceso no aparecen. */
    public List<EmployeeResponse> list() {
        return repository.findByRole(Role.EMPLOYEE).stream()
                .filter(user -> user.isActive() || user.isPending())
                .map(EmployeeResponse::from)
                .sorted(Comparator.comparing(EmployeeResponse::pending).reversed()
                        .thenComparing(EmployeeResponse::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Si ya estaba aprobado no cambia nada: tocar dos veces el botón no da error. */
    @Transactional
    public EmployeeResponse approve(Long id) {
        AppUser user = find(id);
        if (!user.isPending() && !user.isActive()) {
            throw new BusinessRuleException("Ya no tiene acceso. Para que vuelva, invitalo de nuevo.");
        }
        user.approve();
        log.info("Se aprobó el acceso del empleado {}.", id);
        return EmployeeResponse.from(user);
    }

    /**
     * Rechaza a uno pendiente o le quita el acceso a uno aprobado. Su sesión se corta en el momento (ver
     * ActiveUserConverter). No se borra, porque los cobros guardan quién los registró.
     */
    @Transactional
    public void revoke(Long id) {
        find(id).revoke();
        log.info("Se quitó el acceso del empleado {}.", id);
    }

    private AppUser find(Long id) {
        return repository.findByIdAndRole(id, Role.EMPLOYEE)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un empleado con id " + id + "."));
    }
}
