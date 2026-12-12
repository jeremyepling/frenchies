package net.j40climb.frenchies.common.entity.frenchie;

import net.j40climb.frenchies.common.entity.frenchie.CompanionInteraction.Input;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompanionInteractionTest {
    @ParameterizedTest
    @CsvSource({
            // item, main order, idle offhand order, defer when idle, defer during delivery, defer during map or logistics
            "EMPTY,   true,  false, false, false, false",
            "MAP,     true,  true,  true,  true,  true",
            "COMPASS, true,  true,  true,  false, true",
            "BUNDLE,  true,  true,  true,  false, false",
            "TOY,     false, false, true,  false, false",
            "FOOD,    false, false, true,  false, false",
            "OTHER,   false, false, false, false, false"
    })
    void handRouting(Input input, boolean main, boolean off, boolean idle, boolean delivery, boolean guiding) {
        assertEquals(main, CompanionInteraction.isOrder(input, true, false));
        assertEquals(off, CompanionInteraction.isOrder(input, false, false));
        assertEquals(main, CompanionInteraction.isOrder(input, false, true));
        assertEquals(idle, CompanionInteraction.deferToOffhand(input, false, false));
        assertEquals(delivery, CompanionInteraction.deferToOffhand(input, true, false));
        assertEquals(guiding, CompanionInteraction.deferToOffhand(input, true, true));
    }
}
