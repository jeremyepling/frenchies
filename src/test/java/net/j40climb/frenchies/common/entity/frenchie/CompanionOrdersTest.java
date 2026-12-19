package net.j40climb.frenchies.common.entity.frenchie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static net.j40climb.frenchies.common.entity.frenchie.CompanionOrders.Job;
import static net.j40climb.frenchies.common.entity.frenchie.CompanionOrders.Mode;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CompanionOrdersTest {
    @ParameterizedTest
    @EnumSource(CompanionOrders.Interruption.class)
    void emergencyPreemptionDoesNotAbandonCargo(CompanionOrders.Interruption reason) {
        switch (reason) {
            case SURVIVAL -> {
                assertEquals(false, reason.pausesRoute());
                assertEquals(false, reason.replacesMovement());
            }
            case FRONT_PACK, RESTRAINT, DIMENSION_CHANGE, DEATH -> {
                assertEquals(true, reason.pausesRoute());
                assertEquals(false, reason.replacesMovement());
            }
            case FOLLOW, SIT, WHISTLE, NEW_OWNER_ORDER -> {
                assertEquals(true, reason.pausesRoute());
                assertEquals(true, reason.replacesMovement());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Job.class)
    void ordersAndAutonomousJobs(Job job) {
        for (Mode mode : Mode.values()) {
            for (boolean leash : new boolean[]{false, true}) {
                var orders = new CompanionOrders(mode, job, leash);
                boolean following = mode == Mode.FOLLOW && !leash;
                assertEquals(mode != Mode.PASSENGER && job == Job.IDLE, orders.free(), orders::toString);
                assertEquals(following && job == Job.IDLE, orders.canStartPlay(), orders::toString);
                assertEquals(following && (job == Job.IDLE || job == Job.EXPLORING), orders.canAutoBoard(), orders::toString);
                assertEquals(mode == Mode.FOLLOW && job == Job.IDLE, orders.canWarp(), orders::toString);
                boolean route = job == Job.IDLE || job == Job.LOGISTICS;
                assertEquals(route, orders.canClearRoute(), orders::toString);
                boolean guide = route || job == Job.EXPLORING;
                assertEquals(guide && mode != Mode.PASSENGER, orders.canStartTrail(false), orders::toString);
                assertEquals(guide || job == Job.TRACKING, orders.canStartTrail(true), orders::toString);
                boolean mobile = job == Job.IDLE || job == Job.EXPLORING || job == Job.FETCH || job == Job.PARCEL;
                assertEquals(following && mobile, orders.canCatchUp(), orders::toString);
            }
        }
    }
}
