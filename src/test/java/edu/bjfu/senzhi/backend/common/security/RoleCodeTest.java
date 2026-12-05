package edu.bjfu.senzhi.backend.common.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleCodeTest {

    @Test
    void containsExactlySixRoles() {
        assertEquals(6, RoleCode.values().length, "系统必须有且仅有 6 类角色");
    }

    @Test
    void fromCodeResolvesEveryRole() {
        for (RoleCode roleCode : RoleCode.values()) {
            assertEquals(roleCode, RoleCode.fromCode(roleCode.getCode()));
        }
    }

    @Test
    void fromCodeReturnsNullForUnknownOrBlank() {
        assertNull(RoleCode.fromCode("GUEST"));
        assertNull(RoleCode.fromCode(""));
        assertNull(RoleCode.fromCode(null));
    }

    @Test
    void fromCodeOrThrowRejectsUnknown() {
        assertThrows(IllegalArgumentException.class, () -> RoleCode.fromCodeOrThrow("GUEST"));
        assertThrows(IllegalArgumentException.class, () -> RoleCode.fromCodeOrThrow(null));
    }

    @Test
    void isValidReflectsKnownCodes() {
        assertTrue(RoleCode.isValid("SUPER_ADMIN"));
        assertTrue(RoleCode.isValid("USER"));
        assertFalse(RoleCode.isValid("guest"));
        assertFalse(RoleCode.isValid(null));
    }
}
