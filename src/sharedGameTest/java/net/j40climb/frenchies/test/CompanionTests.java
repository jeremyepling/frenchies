package net.j40climb.frenchies.test;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.entity.frenchie.StackRecoveryTests;
import net.j40climb.frenchies.common.entity.frenchie.assistance.DiggingAssistantGameTests;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayInterruptionGameTests;
import net.j40climb.frenchies.common.entity.frenchie.weather.AmbientSnowGameTests;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
//? if >=26.1 {
import net.minecraft.gametest.framework.GameTestInstance;
//?}
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
//? if >=26.1 {
import net.minecraft.gametest.framework.TestData;
//?}
//? if >=26.1 {
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;

//? if >=26.1 {
public record CompanionTests(
        BiFunction<Identifier, TestEnvironmentDefinition<?>, Holder<TestEnvironmentDefinition<?>>> addEnvironment,
        BiConsumer<Identifier, GameTestInstance> addTest) {
//?} else {
/*public record CompanionTests(Consumer<net.minecraft.gametest.framework.TestFunction> addTest) {
    enum Weather { CLEAR, RAIN }
*///?}
    private static final Identifier EMPTY_STRUCTURE = Identifier.withDefaultNamespace("empty");

    //? if <26.1 {
    /*public static final class Generator {
        @net.minecraft.gametest.framework.GameTestGenerator
        public java.util.Collection<net.minecraft.gametest.framework.TestFunction> functions() {
            var report = System.getProperty("frenchies.legacyGameTestReport");
            if (report != null) {
                try {
                    net.minecraft.gametest.framework.GlobalTestReporter.replaceWith(
                            new net.minecraft.gametest.framework.JUnitLikeTestReporter(new java.io.File(report)));
                } catch (javax.xml.parsers.ParserConfigurationException error) {
                    throw new IllegalStateException("Could not initialize the GameTest XML reporter", error);
                }
            }
            var functions = new java.util.ArrayList<net.minecraft.gametest.framework.TestFunction>();
            new CompanionTests(functions::add).register();
            var selector = System.getProperty("frenchies.gameTestFilter", "frenchies:*");
            functions.removeIf(test -> !org.apache.commons.io.FilenameUtils.wildcardMatch(test.testName(), selector));
            return functions;
        }
    }
    *///?}

    public void register() {
        //? if >=26.1 {
        Holder<TestEnvironmentDefinition<?>> defaultEnv = addEnvironment.apply(
                Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "default"),
                new TestEnvironmentDefinition.AllOf());
        //?} else {
        /*var defaultEnv = Weather.CLEAR;
        *///?}
        var yard = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "companion_yard");
        if (System.getenv("FRENCHIES_PROVIDER_EXPECTATIONS") != null) {
            registerTest(defaultEnv, "provider_runtime", ProviderRuntimeGameTest::verify);
        }
        registerPlayTest(yard, "lifecycle_seeded", SeededLifecycleGameTest.maxTicks(), SeededLifecycleGameTest::run);
        //? if neoforge && <26.1 {
        /*if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            registerStructureTest(defaultEnv, "create_conductor_wolf", yard, 1400, h -> CreateConductorGameTests.run(h, false));
            registerStructureTest(defaultEnv, "create_conductor_frenchie", yard, 1400, h -> CreateConductorGameTests.run(h, true));
            registerStructureTest(defaultEnv, "create_conductor_whistle", yard, 1400, CreateConductorGameTests::whistle);
            registerPlayTest(yard, "create_exercise_wheel", 150, OfficialCreateTests::wheel);
            registerPlayTest(yard, "create_wrench_logistics", 400, OfficialCreateTests::logistics);
            registerPlayTest(yard, "create_exercise_wheel_power", 1550, ExerciseWheelGameTests::power);
            registerPlayTest(yard, "create_exercise_wheel_custody", 420, ExerciseWheelGameTests::custody);
            registerPlayTest(yard, "lifecycle_matrix_create_dig_wheel_pack", 500, ExerciseWheelGameTests::digWheelPack);
            registerPlayTest(yard, "create_wrench_chest", 400, CreateLogisticsGameTests::chest);
            registerPlayTest(yard, "create_wrench_unreachable", 600, CreateLogisticsGameTests::unreachablePile);
            registerPlayTest(yard, "create_wrench_boundary", 500, CreateLogisticsGameTests::boundaryResume);
            registerPlayTest(yard, "create_wrench_chute_depot", 500, CreateLogisticsGameTests::chuteToDepot);
            registerPlayTest(yard, "create_wrench_recovery", 650, CreateLogisticsGameTests::recovery);
            registerPlayTest(yard, "create_wrench_stale_clear", 240, CreateLogisticsGameTests::staleClearCommand);
            registerPlayTest(yard, "create_wrench_dimension_reset", 100, CreateLogisticsGameTests::dimensionReset);
            registerPlayTest(yard, "create_wrench_reserved", 600, CreateLogisticsGameTests::reservedAndObstructed);
            registerPlayTest(yard, "create_wrench_belt", 400, CreateLogisticsGameTests::belt);
            registerPlayTest(yard, "create_wrench_unloaded", 1200, CreateLogisticsGameTests::unloadedDestination);
            if (net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")) {
                registerPlayTest(yard, "create_wrench_backpack", 400, CreateLogisticsGameTests::activityExclusivity);
            }
        } else {
            registerPlayTest(yard, "create_absent", 20, MissingCreateTests::recoverCargo);
        }
        *///?}
        registerPlayTest(yard, "village_doghouse_generation", 200, VillageDoghouseGenerationTests::generation);
        registerStructureTest(defaultEnv, "frenchie_bed_adoption", yard, 100, BedAdoptionGameTests::adoption);
        registerStructureTest(defaultEnv, "frenchie_bed_adoption_offhand", yard, 100, BedAdoptionGameTests::offhandAdoption);
        registerPlayTest(yard, "companion_reaction_snow", 1400, TestEnvironmentDefinition.Weather.Type.RAIN,
                CompanionWeatherTests::snow);
        registerPlayTest(yard, "companion_reaction_rain", 3200, TestEnvironmentDefinition.Weather.Type.RAIN,
                CompanionWeatherTests::rain);
        registerPlayTest(yard, "companion_reaction_thunder", 720, CompanionReactionTests::thunder);
        registerPlayTest(yard, "lifecycle_matrix_fetch_whistle_sit_thunder", 540, LifecycleMatrixTests::fetchWhistleSitThunder);
        registerPlayTest(yard, "lifecycle_matrix_sleep_bubbles_owner_hurt", 360, LifecycleMatrixTests::sleepBubblesOwnerHurt);
        registerPlayTest(yard, "lifecycle_matrix_delivery_lava_rescue", 420, LifecycleMatrixTests::deliveryLavaRescue);
        registerPlayTest(yard, "lifecycle_matrix_swim_sit_drowning_shore", 400, LifecycleMatrixTests::swimSitDrowningShore);
        registerPlayTest(yard, "lifecycle_matrix_agility_ball_dimension", 560, h -> LifecycleMatrixTests.agilityBallDimension(h, false));
        registerPlayTest(yard, "lifecycle_matrix_agility_ball_catchup", 560, h -> LifecycleMatrixTests.agilityBallDimension(h, true));
        registerPlayTest(yard, "lifecycle_matrix_repeated_danger", 200, LifecycleMatrixTests::repeatedDanger);
        registerPlayTest(yard, "companion_reaction_fall", 250, CompanionReactionTests::fall);
        registerPlayTest(yard, "companion_reaction_ravine", 250, CompanionReactionTests::ravine);
        registerPlayTest(yard, "companion_reaction_quiet", 1700, TestEnvironmentDefinition.Weather.Type.CLEAR,
                true, CompanionReactionTests::quiet);
        registerPlayTest(yard, "companion_reaction_lava", 180, CompanionReactionTests::lava);
        registerPlayTest(yard, "companion_reaction_herd_cow", 200, h -> CompanionReactionTests.herd(h, false));
        registerPlayTest(yard, "companion_reaction_herd_sheep", 200, h -> CompanionReactionTests.herd(h, true));
        registerPlayTest(yard, "companion_reaction_stick", 480, CompanionReactionTests::stick);
        registerPlayTest(yard, "companion_whistle_unloaded_dismiss", 5000, CompanionWhistleTests::unloadedDismiss);
        registerPlayTest(yard, "companion_whistle_offline_void", 350, CompanionSafetyTests::offlineVoid);
        registerPlayTest(yard, "companion_whistle_offline_void_bed", 350, CompanionSafetyTests::offlineVoidWithBed);
        registerPlayTest(yard, "companion_whistle_fall", 180, CompanionSafetyTests::falling);
        registerPlayTest(yard, "companion_whistle_escape_magma", 250, h -> CompanionSafetyTests.contact(h, Blocks.MAGMA_BLOCK));
        registerPlayTest(yard, "companion_whistle_cactus", 250, h -> CompanionSafetyTests.contact(h, Blocks.CACTUS));
        registerPlayTest(yard, "companion_whistle_fire", 250, h -> CompanionSafetyTests.contact(h, Blocks.FIRE));
        registerPlayTest(yard, "companion_whistle_suffocation", 250, h -> CompanionSafetyTests.contact(h, Blocks.STONE));
        registerPlayTest(yard, "companion_whistle_drowning", 350, h -> CompanionSafetyTests.contact(h, Blocks.WATER));
        registerPlayTest(yard, "companion_whistle_freezing", 250, h -> CompanionSafetyTests.contact(h, Blocks.POWDER_SNOW));
        registerPlayTest(yard, "companion_whistle_front", 75, h -> CompanionWhistleTests.front(h, false));
        registerPlayTest(yard, "companion_whistle_front_blocked", 85, h -> CompanionWhistleTests.front(h, true));
        registerPlayTest(yard, "frenchie_wolf_food_breeding", 250, FrenchieGameTests::wolfFoodBreeding);
        registerPlayTest(yard, "companion_whistle_named_selection", 180, CompanionWhistleTests::namedSelection);
        registerPlayTest(yard, "companion_whistle_creative_full", 60, CompanionWhistleTests::creativeFull);
        registerPlayTest(yard, "companion_minecart_catchup", 130, CompanionWhistleTests::minecartCatchup);
        registerPlayTest(yard, "companion_whistle_selection", 650, CompanionWhistleTests::selection);
        registerPlayTest(yard, "companion_whistle_dimension", 4000, CompanionWhistleTests::dimension);
        registerPlayTest(yard, "companion_whistle_damage", 650, CompanionSafetyTests::damage);
        registerPlayTest(yard, "companion_whistle_reactions", 650, CompanionSafetyTests::reactions);
        registerPlayTest(yard, "companion_whistle_combat", 650, CompanionSafetyTests::combat);
        registerPlayTest(yard, "companion_whistle_void", 650, h -> CompanionSafetyTests.rescue(h, true));
        registerPlayTest(yard, "companion_whistle_trapped", 650, h -> CompanionSafetyTests.rescue(h, false));
        registerPlayTest(yard, "companion_whistle_packed_call", 650, h -> CompanionWhistleTests.courier(h, false, true));
        registerPlayTest(yard, "companion_whistle_packed_dismiss", 650, h -> CompanionWhistleTests.courier(h, true, true));
        registerPlayTest(yard, "companion_whistle_transit_call", 650, h -> CompanionWhistleTests.courier(h, false, false));
        registerPlayTest(yard, "companion_whistle_transit_dismiss", 650, h -> CompanionWhistleTests.courier(h, true, false));
        registerPlayTest(yard, "companion_whistle_boat_call", 650, h -> CompanionWhistleTests.boat(h, false));
        registerPlayTest(yard, "companion_whistle_board_during_approach", 150, CompanionWhistleTests::boardDuringApproach);
        registerPlayTest(yard, "companion_whistle_respawn_sit", 150, CompanionWhistleTests::sitThroughOwnerRespawn);
        registerPlayTest(yard, "companion_whistle_boat_dismiss", 650, h -> CompanionWhistleTests.boat(h, true));
        var toyThrowLane = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "toy_throw_lane");
        registerPlayTest(toyThrowLane, "companion_whistle_powder_courier", 500, CompanionWhistleTests::powderCourier);
        registerPlayTest(toyThrowLane, "play_bubble_distant_chase", 250, BubblePlayTests::distantChase);
        registerPlayTest(yard, "play_bubble_compact_puff", 60, BubblePlayTests::compactPuff);
        registerPlayTest(yard, "play_bubble_toy", 230, BubblePlayTests::toy);
        registerPlayTest(yard, "play_bubble_audience", 260, BubblePlayTests::audience);
        registerPlayTest(yard, "play_bubble_pops", 260, BubblePlayTests::pops);
        registerPlayTest(yard, "play_bubble_group", 250, h -> BubblePlayTests.group(h, false));
        registerPlayTest(yard, "play_bubble_bed_stay", 250, BubblePlayTests::huntBesideBedStay);
        registerPlayTest(yard, "play_bubble_separation", 130, BubblePlayTests::separateFromStayingDog);
        registerPlayTest(yard, "play_bubble_repeat", 260, h -> BubblePlayTests.group(h, true));
        registerPlayTest(yard, "play_bubble_vertical", 120, BubblePlayTests::vertical);
        registerPlayTest(yard, "play_bubble_delivery", 150, BubblePlayTests::delivery);
        registerPlayTest(yard, "play_bubble_nose", 230, BubblePlayTests::nose);
        registerPlayTest(yard, "play_bubble_obstructed_pounce", 150, BubblePlayTests::retryObstructedPounce);
        registerPlayTest(yard, "play_bubble_unreachable", 230, BubblePlayTests::unreachable);
        registerPlayTest(yard, "play_priority_squeak", 190, SlimePlayTests::squeakDuringSlimePlay);
        registerPlayTest(toyThrowLane, "play_priority_throw", 270, SlimePlayTests::throwDuringSlimePlay);
        registerPlayTest(toyThrowLane, "play_priority_bubbles", 190, SlimePlayTests::bubblesDuringSlimePlay);
        registerPlayTest(yard, "play_slime_sequence", 420, SlimePlayTests::sequence);
        registerPlayTest(yard, "play_slime_damage", 230, SlimePlayTests::damage);
        registerPlayTest(yard, "play_slime_warning", 200, SlimePlayTests::warning);
        registerPlayTest(yard, "play_slime_unsafe_footing", 150, SlimePlayTests::unsafeFooting);
        registerPlayTest(yard, "play_slime_blocked", 200, SlimePlayTests::blocked);
        registerPlayTest(yard, "play_slime_vanilla", 250, SlimePlayTests::vanilla);
        registerPlayTest(yard, "play_digging_assistant", 200, DiggingAssistantGameTests::sequenceAndCustody);
        registerPlayTest(yard, "play_digging_interrupt", 150, DiggingAssistantGameTests::commandInterrupts);
        registerPlayTest(yard, "play_weather_snowball", 250, WeatherPlayTests::snowball);
        registerPlayTest(yard, "play_weather_snow_ambient", 250, AmbientSnowGameTests::diveWithoutSnowball);
        registerPlayTest(yard, "play_weather_swim", 200, WeatherPlayTests::swim);
        registerPlayTest(yard, "adventure_mining", 1200, TestEnvironmentDefinition.Weather.Type.CLEAR, true, AdventureOutfitGameTests::mining);
        registerPlayTest(yard, "adventure_scuba", 600, TestEnvironmentDefinition.Weather.Type.CLEAR, true, AdventureOutfitGameTests::scuba);
        registerPlayTest(yard, "adventure_scuba_from_shore", 240, TestEnvironmentDefinition.Weather.Type.CLEAR, true,
                AdventureOutfitGameTests::scubaFromShore);
        registerPlayTest(yard, "adventure_thunder", 1200, AdventureOutfitGameTests::thunder);
        registerPlayTest(yard, "adventure_snow", 1150, TestEnvironmentDefinition.Weather.Type.RAIN, true, AdventureOutfitGameTests::snow);
        registerPlayTest(yard, "owner_menu_coat", 100, TrickBellyTests::menuCoat);
        registerPlayTest(yard, "owner_menu_orders", 100, TrickBellyTests::menuOrders);
        registerPlayTest(yard, "owner_menu_dismiss_to_bed", 400, FurnitureGameTests::dismissToBed);
        registerPlayTest(yard, "play_trick_backflop", 200, TrickBellyTests::trick);
        registerPlayTest(yard, "play_belly_rub", 500, h -> TrickBellyTests.belly(h, true));
        registerPlayTest(yard, "play_belly_offer_ignored", 500, h -> TrickBellyTests.belly(h, false));
        registerPlayTest(yard, "play_petting", 240, TrickBellyTests::pet);
        registerPlayTest(yard, "play_affection_orders", 150, TrickBellyTests::orders);
        registerPlayTest(yard, "play_whistle_interruptions", 400, PlayInterruptionGameTests::whistleDuringPlay);
        registerPlayTest(yard, "companion_fetch", 550, CompanionTravelTests::fetch);
        registerPlayTest(yard, "companion_snow_fetch_return", 400, h -> CompanionSnowTests.fetch(h, false));
        registerPlayTest(yard, "companion_snow_fetch_reclaimed", 400, h -> CompanionSnowTests.fetch(h, true));
        registerPlayTest(yard, "companion_snow_powder_walk", 240, CompanionSnowTests::powderWalk);
        registerPlayTest(yard, "companion_snow_powder_sit", 100, CompanionSnowTests::sitOnPowder);
        registerPlayTest(yard, "companion_fetch_partial_block", 220, CompanionTravelTests::fetchPartialBlock);
        registerPlayTest(yard, "companion_fetch_water_surface", 450, h -> CompanionTravelTests.fetchWater(h, false));
        registerPlayTest(yard, "companion_fetch_water_submerged", 450, h -> CompanionTravelTests.fetchWater(h, true));
        registerPlayTest(yard, "companion_fetch_ready", 420, CompanionPlayTests::fetchReady);
        registerPlayTest(yard, "companion_fetch_front_blocked", 210, CompanionPlayTests::frontBlocked);
        registerPlayTest(yard, "companion_fetch_from_pet_bed", 420, FurnitureGameTests::fetchFromPetBed);
        registerPlayTest(yard, "companion_fetch_bed_stay", 320, FurnitureGameTests::fetchWithBedStay);
        registerStructureTest(defaultEnv, "companion_fetch_charged_trajectory", toyThrowLane, 220, ToyThrowTests::trajectory);
        registerStructureTest(defaultEnv, "companion_fetch_charge_wall", yard, 120, h -> ToyThrowTests.impact(h, false));
        registerStructureTest(defaultEnv, "companion_fetch_charge_entity", yard, 120, h -> ToyThrowTests.impact(h, true));
        registerStructureTest(defaultEnv, "companion_fetch_charge_cancel", yard, 100, ToyThrowTests::cancel);
        registerStructureTest(defaultEnv, "companion_captain", yard, 550, CompanionTravelTests::captain);
        registerTest(defaultEnv, "dog_treat_registration", DogTreatGameTests::registration);
        if (DogTreatGameTests.hasFarmersDelight()) {
            registerStructureTest(defaultEnv, "dog_treat_feeding", yard, 60, DogTreatGameTests::feeding);
            registerStructureTest(defaultEnv, "dog_treat_cooking", yard, 650, DogTreatGameTests::cooking);
        }
        if (Boolean.getBoolean("frenchies.gameTestWaystones")) {
            registerStructureTest(defaultEnv, "companion_waystones", yard, 1500, WaystonesTravelTests::travel);
        }
        //? if neoforge {
        if (net.j40climb.frenchies.common.entity.frenchie.backpack.DogBackpackIntegration.enabled()) {
            registerStructureTest(defaultEnv, "sophisticated_backpack_custody", yard, 60, SophisticatedBackpackGameTests::custody);
            registerStructureTest(defaultEnv, "sophisticated_backpack_menu", yard, 60, SophisticatedBackpackGameTests::menu);
            registerStructureTest(defaultEnv, "sophisticated_backpack_persistence", yard, 60, SophisticatedBackpackGameTests::persistence);
            registerStructureTest(defaultEnv, "sophisticated_backpack_death_recovery", yard, 100, SophisticatedBackpackGameTests::deathRecovery);
        }
        //?}
        registerPlayTest(yard, "companion_audience", 550, CompanionPlayTests::audience);
        registerPlayTest(yard, "frenchie_warning_sight", 160, FrenchieAwarenessGameTests::warningSight);
        registerPlayTest(yard, "frenchie_explorer_maps", 100, ExplorerFrenchieGameTests::maps);
        registerPlayTest(yard, "frenchie_explorer_pacing", 420, ExplorerFrenchieGameTests::pacing);
        registerPlayTest(yard, "frenchie_explorer_route", 420, ExplorerFrenchieGameTests::route);
        registerPlayTest(yard, "frenchie_explorer_travel", 2400, ExplorerFrenchieGameTests::travel);
        registerPlayTest(yard, "frenchie_explorer_treasure", 420, h -> ExplorerFrenchieGameTests.treasure(h, true));
        registerPlayTest(yard, "frenchie_explorer_treasure_missing", 240, h -> ExplorerFrenchieGameTests.treasure(h, false));
        registerPlayTest(yard, "frenchie_explorer_enderman", 220, ExplorerFrenchieGameTests::enderman);
        registerStructureTest(defaultEnv, "frenchie_bedtime", yard, 100, FrenchieAwarenessGameTests::bedtime);
        registerTest(defaultEnv, "frenchie_sleep_pose_save", FrenchieGameTests::sleepPoseSave);
        registerStructureTest(defaultEnv, "frenchie_pet_bed_assignment", yard, 100, FurnitureGameTests::bedAssignment);
        registerPlayTest(yard, "frenchie_pet_bed_blocked_recovery", 300,
                TestEnvironmentDefinition.Weather.Type.CLEAR, false, 14000, FurnitureGameTests::blockedBedRecovery);
        registerPlayTest(yard, "frenchie_night_awake", 100, TestEnvironmentDefinition.Weather.Type.CLEAR,
                false, 18000, FurnitureGameTests::nightAwake);
        registerPlayTest(yard, "frenchie_pet_bed_daytime_wake", 340, h -> FurnitureGameTests.petBedWake(h, false));
        registerPlayTest(yard, "frenchie_pet_bed_night_wake", 340, TestEnvironmentDefinition.Weather.Type.CLEAR,
                false, 18000, h -> FurnitureGameTests.petBedWake(h, true));
        registerStructureTest(defaultEnv, "frenchie_village_home_adoption", yard, 100, FurnitureGameTests::villageHomeAdoption);
        registerPlayTest(yard, "frenchie_furniture_food_bowl", 900, FurnitureGameTests::foodBowlMoment);
        registerPlayTest(yard, "frenchie_furniture_water_bowl", 900, FurnitureGameTests::waterBowlMoment);
        registerPlayTest(yard, "frenchie_furniture_basket_custody", 100, FurnitureGameTests::basketCustody);
        registerPlayTest(yard, "frenchie_furniture_basket_bed_play", 1600, FurnitureGameTests::basketBedPlay);
        registerPlayTest(yard, "frenchie_furniture_basket_retry", 1100, FurnitureGameTests::basketRetry);
        registerPlayTest(yard, "frenchie_furniture_basket", 900, FurnitureGameTests::basketMoment);
        registerPlayTest(yard, "frenchie_home_yard_stay_recall", 650, FurnitureGameTests::stayAtBedAndRecall);
        registerPlayTest(yard, "frenchie_home_yard_broken_bed", 180, FurnitureGameTests::brokenStayBed);
        registerPlayTest(yard, "frenchie_home_yard_vanilla_lead", 240, FurnitureGameTests::leadOnFence);
        registerPlayTest(yard, "frenchie_home_yard_feeding_station", 900, FurnitureGameTests::feedingStationMoment);
        registerPlayTest(yard, "frenchie_agility_course_success", 320, FurnitureGameTests::jumpCourse);
        registerPlayTest(yard, "frenchie_agility_course_thunder", 250, FurnitureGameTests::thunderCourse);
        registerPlayTest(yard, "frenchie_agility_weave_ramp", 320, FurnitureGameTests::weaveAndRampCourse);
        registerPlayTest(yard, "frenchie_agility_tunnel", 200, FurnitureGameTests::tunnelCourse);
        registerPlayTest(yard, "frenchie_agility_course_blocked", 180, FurnitureGameTests::blockedCourse);
        registerTest(defaultEnv, "frenchie_owner_orders", FrenchieGameTests::ownerOrders);
        registerTest(defaultEnv, "frenchie_death_trail", FrenchieTrackingGameTests::trackDeath);
        registerTest(defaultEnv, "frenchie_delivery_creative_parcel", FrenchieDeliveryGameTests::creativeParcel);
        registerStructureTest(defaultEnv, "frenchie_delivery_signed_cancel", yard, 500, FrenchieDeliveryGameTests::cancelSignedDelivery);
        registerStructureTest(defaultEnv, "frenchie_unavailable_cargo", yard, 100, h -> FrenchieDeliveryGameTests.unavailableStack(h, false));
        registerStructureTest(defaultEnv, "frenchie_unavailable_parcel", yard, 100, h -> FrenchieDeliveryGameTests.unavailableStack(h, true));
        registerStructureTest(defaultEnv, "frenchie_unavailable_death", yard, 100, StackRecoveryTests::death);
        registerStructureTest(defaultEnv, "frenchie_legacy_stack_claim", yard, 100, StackRecoveryTests::legacyClaim);
        registerStructureTest(defaultEnv, "frenchie_courier_death", yard, 100, StackRecoveryTests::courierDeath);
        registerStructureTest(defaultEnv, "frenchie_death_missing_bed", yard, 150, h -> StackRecoveryTests.badBed(h, false));
        registerStructureTest(defaultEnv, "frenchie_death_blocked_bed", yard, 150, h -> StackRecoveryTests.badBed(h, true));
        registerTest(defaultEnv, "frenchie_compass_orders", FrenchieDeliveryGameTests::compassOrders);
        registerStructureTest(defaultEnv, "frenchie_home_recall",
                FrenchiePen.STRUCTURE, 3000, FrenchieRecallGameTests::recallParkedDog);
        registerStructureTest(defaultEnv, "frenchie_home_bed_interaction", yard, 100, FrenchieRecallGameTests::sendUsingBed);
        registerStructureTest(defaultEnv, "frenchie_delivery_packed_cancel", yard, 100, FrenchieDeliveryGameTests::packAndCancel);
        registerStructureTest(defaultEnv, "mailbox_offline_delivery", FrenchiePen.STRUCTURE, 900, h -> FrenchieDeliveryGameTests.mailbox(h, "offline"));
        registerStructureTest(defaultEnv, "mailbox_renamed_delivery", FrenchiePen.STRUCTURE, 900, h -> FrenchieDeliveryGameTests.mailbox(h, "renamed"));
        registerStructureTest(defaultEnv, "mailbox_full_return", FrenchiePen.STRUCTURE, 900, h -> FrenchieDeliveryGameTests.mailbox(h, "full"));
        registerStructureTest(defaultEnv, "mailbox_removed_return", FrenchiePen.STRUCTURE, 900, h -> FrenchieDeliveryGameTests.mailbox(h, "removed"));
        registerStructureTest(defaultEnv, "frenchie_delivery_recipient_full",
                FrenchiePen.STRUCTURE, 900, FrenchieDeliveryGameTests::fullRecipient);
        registerStructureTest(defaultEnv, "frenchie_delivery_recipient_disconnect",
                FrenchiePen.STRUCTURE, 500, FrenchieDeliveryGameTests::disconnectedRecipient);
        registerStructureTest(defaultEnv, "frenchie_delivery_cross_dimension",
                FrenchiePen.STRUCTURE, 2400, FrenchieDeliveryGameTests::crossDimension);
        registerStructureTest(defaultEnv, "frenchie_delivery_blocked_departure",
                FrenchiePen.STRUCTURE, 650, FrenchieDeliveryGameTests::blockedDeparture);
        registerTest(defaultEnv, "frenchie_delivery_legacy_bed_pickup", FrenchieDeliveryGameTests::legacyBedPickup);
        registerStructureTest(defaultEnv, "frenchie_delivery_respawn_preview", yard, 100, FrenchieBedPreviewGameTest::respawnPreview);
        registerStructureTest(defaultEnv, "frenchie_delivery_unloaded_bed",
                FrenchiePen.STRUCTURE, 4000, FrenchieDeliveryGameTests::unloadedHomeBed);
        var accessories = new java.util.LinkedHashMap<String, AccessorySlots.Slot>();
        AccessorySlots.installed(accessories::put);
        accessories.forEach((id, slot) -> registerStructureTest(defaultEnv,
                "frenchie_frontpack_" + id, yard, 100, h -> AccessoryFrontpackGameTest.carry(h, slot)));
        if (accessories.containsKey("curios") && accessories.containsKey("baubles")) {
            registerStructureTest(defaultEnv, "frenchie_frontpack_curios_baubles", yard, 100,
                    h -> AccessoryFrontpackGameTest.carry(h, accessories.get("baubles"), accessories.get("curios")));
        }
        registerStructureTest(defaultEnv, "frenchie_frontpack_respawn_release", yard, 100, FrenchieGameTests::frontpackRespawnRelease);
        registerStructureTest(defaultEnv, "frenchie_frontpack_safe_release", yard, 100, FrenchieGameTests::frontpackSafeRelease);
        registerStructureTest(defaultEnv, "frenchie_frontpack_blocked_release", yard, 100,
                FrenchieGameTests::frontpackBlockedRelease);
        registerStructureTest(defaultEnv, "frenchie_frontpack_unequip_release", yard, 100,
                FrenchieDeliveryGameTests::unequipPackedCourier);
        registerStructureTest(defaultEnv, "frenchie_frontpack_pending_delivery_reload",
                FrenchiePen.STRUCTURE, 500, FrenchieDeliveryGameTests::pendingDeliveryReload);
        registerTest(defaultEnv, "frenchie_frontpack_appearance", FrenchieGameTests::frontpackAppearance);
        registerTest(defaultEnv, "frenchie_frontpack_right_click_equip", FrontpackEquipGameTest::equipFromHand);
        registerTest(defaultEnv, "frenchie_frontpack_dye", FrontpackDyeGameTest::craftAndWash);
        registerTest(defaultEnv, "frenchie_frontpack_elytra", FrontpackElytraGameTest::craftAndRepair);
    }

    // Audience scans, production limits, and creeper warnings reach into adjacent structures.
    private void registerPlayTest(Identifier yard, String name, int ticks, Consumer<GameTestHelper> test) {
        registerPlayTest(yard, name, ticks, TestEnvironmentDefinition.Weather.Type.CLEAR, test);
    }

    private void registerPlayTest(Identifier yard, String name, int ticks,
                                  TestEnvironmentDefinition.Weather.Type weather, Consumer<GameTestHelper> test) {
        registerPlayTest(yard, name, ticks, weather, weather != TestEnvironmentDefinition.Weather.Type.CLEAR, test);
    }

    private void registerPlayTest(Identifier yard, String name, int ticks,
                                  TestEnvironmentDefinition.Weather.Type weather, boolean skyAccess, Consumer<GameTestHelper> test) {
        registerPlayTest(yard, name, ticks, weather, skyAccess, 6000, test);
    }

    private void registerPlayTest(Identifier yard, String name, int ticks,
                                  TestEnvironmentDefinition.Weather.Type weather, boolean skyAccess, int time,
                                  Consumer<GameTestHelper> test) {
        //? if >=26.1 {
        var environment = addEnvironment.apply(Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, name),
                new TestEnvironmentDefinition.Weather(weather));
        registerStructureTest(environment, name, yard, ticks, skyAccess, h -> {
            // The registered dimension clock is available when the server starts the case.
            var level = h.getLevel();
            var clock = level.dimensionType().defaultClock().orElseThrow();
            var daylight = TestEnvironmentDefinition.activate(new TestEnvironmentDefinition.ClockTime(clock, time), level);
            h.testInfo.addListener(new GameTestListener() {
                @Override public void testStructureLoaded(GameTestInfo info) {}
                @Override public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
                @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { daylight.teardown(); }
                @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { daylight.teardown(); }
            });
            test.accept(h);
        });
        //?} else {
        /*var testId = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, name).toString();
        addTest.accept(new net.minecraft.gametest.framework.TestFunction(testId, testId, yard.toString(), Rotation.NONE, ticks,
                20, true, false, 1, 1, skyAccess, helper -> {
                    var level = helper.getLevel();
                    level.setWeatherParameters(weather == Weather.CLEAR ? ticks + 1200 : 0, ticks + 1200, weather == Weather.RAIN, false);
                    helper.setDayTime(time);
                    test.accept(new LegacyGameTestHelper(helper));
                }));
        *///?}
    }

    private void registerStructureTest(
            Holder<TestEnvironmentDefinition<?>> env,
            String name,
            Identifier structure,
            int maxTicks,
            Consumer<GameTestHelper> testFunction
    ) {
        registerStructureTest(env, name, structure, maxTicks, false, testFunction);
    }

    private void registerStructureTest(Holder<TestEnvironmentDefinition<?>> env, String name, Identifier structure,
                                       int maxTicks, boolean skyAccess, Consumer<GameTestHelper> testFunction) {
        //? if >=26.1 {
        Identifier testId = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, name);

        TestData<Holder<TestEnvironmentDefinition<?>>> testData = new TestData<>(
                env,
                //? if >=26.3 {
                /*net.minecraft.world.level.Level.OVERWORLD,
                *///?}
                structure,
                maxTicks,
                20, // setupTicks - give block entities time to load
                true, Rotation.NONE, false, 1, 1, skyAccess, 0
        );

        addTest.accept(testId, new SimpleGameTestInstance(testData, testFunction));
        //?} else {
        /*var id = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, name).toString();
        addTest.accept(new net.minecraft.gametest.framework.TestFunction(id, id, structure.toString(), Rotation.NONE,
                maxTicks, 20, true, false, 1, 1, skyAccess, helper -> testFunction.accept(new LegacyGameTestHelper(helper))));
        *///?}
    }

    /**
     * Register a test with the default empty structure and settings.
     */
    private void registerTest(
            Holder<TestEnvironmentDefinition<?>> env,
            String name,
            Consumer<GameTestHelper> testFunction
    ) {
        //? if >=26.1 {
        Identifier testId = Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, name);

        TestData<Holder<TestEnvironmentDefinition<?>>> testData = new TestData<>(
                env,
                EMPTY_STRUCTURE,
                100, // maxTicks
                0,   // setupTicks
                true  // required
        );

        // Create a SimpleGameTestInstance wrapper
        addTest.accept(testId, new SimpleGameTestInstance(testData, testFunction));
        //?} else {
        /*registerStructureTest(env, name, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "empty"), 100, false, testFunction);
        *///?}
    }
}
