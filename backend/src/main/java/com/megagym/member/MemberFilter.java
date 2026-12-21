package com.megagym.member;

import com.megagym.fee.MemberStatus;

/**
 * Filtros de la lista de socios. Se combinan entre sí (AND).
 *
 * @param search     nombre, apellido o DNI; null o vacío = sin filtro
 * @param incomplete true = solo los que no tienen DNI cargado
 * @param status     null = cualquier estado
 * @param withDebt   true = solo los que tienen saldo pendiente
 */
public record MemberFilter(String search, boolean incomplete, MemberStatus status, boolean withDebt) {
}
