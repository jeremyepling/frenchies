# Creative world settings
gamerule minecraft:respawn_radius 0
gamerule minecraft:spawn_mobs false
gamerule minecraft:advance_weather false
gamerule minecraft:advance_time false
gamerule minecraft:keep_inventory true
gamerule minecraft:command_block_output false
time set day
weather clear
setworldspawn 0 64 6 180 0

# Main paths and signs
fill -22 63 -1 46 63 1 minecraft:dirt_path
fill -2 63 -24 0 63 27 minecraft:dirt_path
fill -22 63 12 49 63 14 minecraft:dirt_path
fill -19 63 -1 -17 63 14 minecraft:dirt_path
fill 39 63 1 41 63 13 minecraft:dirt_path
setblock -17 64 3 minecraft:stripped_spruce_log
setblock -17 65 3 minecraft:spruce_fence
setblock -17 66 3 minecraft:lantern
setblock 3 64 3 minecraft:stripped_spruce_log
setblock 3 65 3 minecraft:spruce_fence
setblock 3 66 3 minecraft:lantern
setblock 24 64 3 minecraft:stripped_spruce_log
setblock 24 65 3 minecraft:spruce_fence
setblock 24 66 3 minecraft:lantern
setblock 44 64 3 minecraft:stripped_spruce_log
setblock 44 65 3 minecraft:spruce_fence
setblock 44 66 3 minecraft:lantern
setblock -16 64 16 minecraft:stripped_spruce_log
setblock -16 65 16 minecraft:spruce_fence
setblock -16 66 16 minecraft:lantern
setblock 4 64 16 minecraft:stripped_spruce_log
setblock 4 65 16 minecraft:spruce_fence
setblock 4 66 16 minecraft:lantern
setblock 25 64 16 minecraft:stripped_spruce_log
setblock 25 65 16 minecraft:spruce_fence
setblock 25 66 16 minecraft:lantern
setblock 46 64 16 minecraft:stripped_spruce_log
setblock 46 65 16 minecraft:spruce_fence
setblock 46 66 16 minecraft:lantern
setblock -3 64 -17 minecraft:stripped_spruce_log
setblock -3 65 -17 minecraft:spruce_fence
setblock -3 66 -17 minecraft:lantern
setblock 45 64 -19 minecraft:stripped_spruce_log
setblock 45 65 -19 minecraft:spruce_fence
setblock 45 66 -19 minecraft:lantern
setblock 0 64 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["FRENCHIE","FIELD DAY","Take bones first","Kennel to west"],has_glowing_text:1b,color:"white"}}
setblock 2 64 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["N  Agility","E  Fetch pond","S  Workshop","SE  Village"],has_glowing_text:1b,color:"white"}}
setblock -2 64 3 minecraft:barrel[facing=up]{CustomName:"Welcome kit"}
item replace block -2 64 3 container.0 with minecraft:bone 48
item replace block -2 64 3 container.1 with frenchies:frenchie_spawn_egg 4
item replace block -2 64 3 container.2 with frenchies:frenchie_whistle 1
item replace block -2 64 3 container.3 with minecraft:glow_berries 16
item replace block -2 64 3 container.4 with minecraft:name_tag 1
item replace block -2 64 3 container.5 with minecraft:lead 1
item replace block -2 64 3 container.6 with frenchies:bubble_toy 1
item replace block -2 64 3 container.7 with frenchies:squeaky_toy 1
item replace block -2 64 3 container.8 with minecraft:oak_boat 1

# Adoption kennel and home furniture
place template frenchies:village/plains/doghouse -13 63 -6
setblock -10 64 -6 minecraft:air
setblock -6 64 -3 frenchies:toy_basket
setblock -5 64 0 frenchies:tether_post
setblock -10 64 -8 minecraft:spruce_sign[rotation=8]{front_text:{messages:["KENNEL","Bone to adopt","Whistle on bed","to set home"],has_glowing_text:1b,color:"white"}}
setblock -7 64 2 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Bowls + basket","Idle nearby","Lead dog, then","use tether post"],has_glowing_text:1b,color:"white"}}
setblock -7 64 1 minecraft:barrel[facing=up]{CustomName:"Furniture and leads"}
item replace block -7 64 1 container.0 with minecraft:bone 32
item replace block -7 64 1 container.1 with minecraft:lead 6
item replace block -7 64 1 container.2 with frenchies:dog_bed 1
item replace block -7 64 1 container.3 with frenchies:food_bowl 1
item replace block -7 64 1 container.4 with frenchies:water_bowl 1
item replace block -7 64 1 container.5 with frenchies:toy_basket 1
item replace block -7 64 1 container.6 with frenchies:tether_post 1

# Pet garden
setblock 6 64 4 minecraft:spruce_stairs[facing=north]
setblock 7 64 4 minecraft:spruce_stairs[facing=north]
setblock 8 64 4 minecraft:spruce_stairs[facing=north]
setblock 5 64 2 minecraft:spruce_sign[rotation=0]{front_text:{messages:["PET GARDEN","Stand and look","Click on lean","Crouch for roll"],has_glowing_text:1b,color:"white"}}
setblock 10 64 2 minecraft:barrel[facing=up]{CustomName:"Play kit"}
item replace block 10 64 2 container.0 with frenchies:bubble_toy 1
item replace block 10 64 2 container.1 with minecraft:bone 1
item replace block 10 64 2 container.2 with minecraft:slime_spawn_egg 3
item replace block 10 64 2 container.3 with minecraft:snowball 16
item replace block 10 64 2 container.4 with minecraft:brush 1

# Prelinked east-facing agility course and spare supplies
setblock 4 64 -22 frenchies:agility_hurdle[facing=east]
setblock 4 63 -25 minecraft:yellow_concrete
setblock 4 64 -26 minecraft:spruce_sign[rotation=8]{front_text:{messages:["HURDLE","Course runs east","",""],has_glowing_text:1b,color:"white"}}
setblock 11 64 -22 frenchies:agility_hoop[facing=east]
setblock 11 63 -25 minecraft:yellow_concrete
setblock 11 64 -26 minecraft:spruce_sign[rotation=8]{front_text:{messages:["HOOP","Course runs east","",""],has_glowing_text:1b,color:"white"}}
setblock 18 64 -22 frenchies:agility_weave[facing=east]
setblock 18 63 -25 minecraft:yellow_concrete
setblock 18 64 -26 minecraft:spruce_sign[rotation=8]{front_text:{messages:["WEAVE","Course runs east","",""],has_glowing_text:1b,color:"white"}}
setblock 25 64 -22 frenchies:agility_ramp[facing=east]
setblock 25 63 -25 minecraft:yellow_concrete
setblock 25 64 -26 minecraft:spruce_sign[rotation=8]{front_text:{messages:["RAMP","Course runs east","",""],has_glowing_text:1b,color:"white"}}
setblock 32 64 -22 frenchies:agility_tunnel[facing=east]
setblock 32 63 -25 minecraft:yellow_concrete
setblock 32 64 -26 minecraft:spruce_sign[rotation=8]{front_text:{messages:["TUNNEL","Course runs east","",""],has_glowing_text:1b,color:"white"}}
fill 0 63 -24 0 63 -20 minecraft:lime_concrete
fill 36 63 -24 36 63 -20 minecraft:white_concrete
setblock -2 64 -18 minecraft:barrel[facing=up]{CustomName:"Course and spare equipment"}
item replace block -2 64 -18 container.0 with frenchies:agility_baton[minecraft:custom_name="Field Day course",minecraft:custom_data={"frenchies:agility_course":{dimension:"minecraft:overworld",obstacles:[L;1374389444672L,3298534793280L,5222680141888L,7146825490496L,9070970839104L]}}] 1
item replace block -2 64 -18 container.1 with frenchies:agility_baton 1
item replace block -2 64 -18 container.2 with frenchies:agility_hurdle 1
item replace block -2 64 -18 container.3 with frenchies:agility_hoop 1
item replace block -2 64 -18 container.4 with frenchies:agility_weave 1
item replace block -2 64 -18 container.5 with frenchies:agility_ramp 1
item replace block -2 64 -18 container.6 with frenchies:agility_tunnel 1
item replace block -2 64 -18 container.7 with minecraft:oak_planks 16
setblock 0 64 -18 minecraft:spruce_sign[rotation=0]{front_text:{messages:["READY COURSE","Use named baton","on standing dog","Run east >>>"],has_glowing_text:1b,color:"white"}}

# Measured fetch lane and swimming pond
fill 3 63 -11 3 63 -8 minecraft:white_concrete
setblock 3 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["0 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
fill 13 63 -11 13 63 -8 minecraft:white_concrete
setblock 13 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["10 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
fill 23 63 -11 23 63 -8 minecraft:orange_concrete
setblock 23 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["20 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
setblock 1 64 -7 minecraft:barrel[facing=up]{CustomName:"Fetch toys"}
item replace block 1 64 -7 container.0 with frenchies:squeaky_toy 1
item replace block 1 64 -7 container.1 with frenchies:squeaky_toy 1
item replace block 1 64 -7 container.2 with frenchies:squeaky_toy 1
item replace block 1 64 -7 container.3 with frenchies:bubble_toy 1
fill 28 57 -15 44 63 -3 minecraft:sand
fill 29 58 -14 43 63 -4 minecraft:water
fill 29 58 -14 29 62 -4 minecraft:sand
fill 30 58 -14 30 61 -4 minecraft:sand
fill 31 58 -14 31 60 -4 minecraft:sand
fill 32 58 -14 32 59 -4 minecraft:sand
setblock 29 64 -2 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SWIM + FETCH","Shallow west","Deep east","Boat in barrel"],has_glowing_text:1b,color:"white"}}
setblock 31 64 -2 minecraft:barrel[facing=up]{CustomName:"Dock"}
item replace block 31 64 -2 container.0 with minecraft:oak_boat 1
item replace block 31 64 -2 container.1 with frenchies:squeaky_toy 1
item replace block 31 64 -2 container.2 with minecraft:oak_chest_boat 1

# Carrier, bedside courier, and time controls
setblock 14 63 6 minecraft:crafting_table
setblock 15 64 6 minecraft:water_cauldron[level=3]
setblock 16 64 6 minecraft:anvil
setblock 14 64 7 minecraft:barrel[facing=up]{CustomName:"Carrier supplies"}
item replace block 14 64 7 container.0 with frenchies:front_pack 1
item replace block 14 64 7 container.1 with frenchies:winged_front_pack 1
item replace block 14 64 7 container.2 with minecraft:elytra 1
item replace block 14 64 7 container.3 with minecraft:phantom_membrane 1
item replace block 14 64 7 container.4 with minecraft:leather 12
item replace block 14 64 7 container.5 with minecraft:string 12
item replace block 14 64 7 container.6 with minecraft:cyan_dye 4
item replace block 14 64 7 container.7 with minecraft:red_dye 4
item replace block 14 64 7 container.8 with frenchies:frenchie_whistle 1
item replace block 14 64 7 container.9 with minecraft:firework_rocket 16
setblock 14 64 9 minecraft:spruce_sign[rotation=0]{front_text:{messages:["FRONT PACK","Equip on chest","Crouch + use dog","Use air to exit"],has_glowing_text:1b,color:"white"}}
setblock 20 64 6 minecraft:red_bed[part=foot,facing=east]
setblock 21 64 6 minecraft:red_bed[part=head,facing=east]
setblock 23 64 6 minecraft:barrel[facing=up]{CustomName:"Bed and post office"}
item replace block 23 64 6 container.0 with minecraft:bundle 1
item replace block 23 64 6 container.1 with minecraft:emerald 3
item replace block 23 64 6 container.2 with minecraft:compass 1
item replace block 23 64 6 container.3 with minecraft:recovery_compass 1
item replace block 23 64 6 container.4 with minecraft:clock 1
setblock 20 64 8 minecraft:spruce_sign[rotation=0]{front_text:{messages:["POST + PILLOW","Set spawn in bed","Bundle on dog","Choose Your bed"],has_glowing_text:1b,color:"white"}}
setblock 25 64 6 minecraft:command_block{Command:"time set midnight",TrackOutput:0b}
setblock 25 65 6 minecraft:stone_button[face=floor]
setblock 25 64 7 minecraft:spruce_sign[rotation=0]{front_text:{messages:["NIGHT","Test bed / naps","",""],has_glowing_text:1b,color:"white"}}
setblock 27 64 6 minecraft:command_block{Command:"time set day",TrackOutput:0b}
setblock 27 65 6 minecraft:stone_button[face=floor]
setblock 27 64 7 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DAY","After sleep","",""],has_glowing_text:1b,color:"white"}}

# Linked Nether portals and safe receiving room
fill -22 63 5 -19 67 5 minecraft:obsidian
fill -21 64 5 -20 66 5 minecraft:nether_portal[axis=x]
setblock -20 64 7 minecraft:spruce_sign[rotation=0]{front_text:{messages:["NETHER FAN","Enter portal","Whistle for dog","Watch the tongue"],has_glowing_text:1b,color:"white"}}
execute in minecraft:the_nether run fill -10 59 -8 5 71 9 minecraft:polished_blackstone_bricks
execute in minecraft:the_nether run fill -9 60 -7 4 70 8 minecraft:air
execute in minecraft:the_nether run fill -9 63 -7 4 63 8 minecraft:polished_basalt
execute in minecraft:the_nether run fill -4 63 1 -1 67 1 minecraft:obsidian
execute in minecraft:the_nether run fill -3 64 1 -2 66 1 minecraft:nether_portal[axis=x]
execute in minecraft:the_nether run setblock -8 66 -6 minecraft:shroomlight
execute in minecraft:the_nether run setblock 3 66 -6 minecraft:shroomlight
execute in minecraft:the_nether run setblock -8 66 7 minecraft:shroomlight
execute in minecraft:the_nether run setblock 3 66 7 minecraft:shroomlight
execute in minecraft:the_nether run setblock -1 64 4 minecraft:spruce_sign[rotation=0]{front_text:{messages:["COOLING FAN","Call your dog","Listen and watch","Portal to return"],has_glowing_text:1b,color:"white"}}

# Herd, digging, snow, and cave trials
fill -28 64 16 -16 64 16 minecraft:oak_fence
fill -28 64 26 -16 64 26 minecraft:oak_fence

# Herd, digging, snow, and cave trials
fill -28 64 16 -28 64 26 minecraft:oak_fence
fill -16 64 16 -16 64 26 minecraft:oak_fence
setblock -22 64 16 minecraft:oak_fence_gate[facing=north]
summon minecraft:sheep -25 64 20 {PersistenceRequired:1b}
summon minecraft:cow -21 64 21 {PersistenceRequired:1b}
summon minecraft:sheep -18 64 23 {PersistenceRequired:1b}
setblock -15 64 17 minecraft:barrel[facing=up]{CustomName:"Field supplies"}
item replace block -15 64 17 container.0 with minecraft:wheat 32
item replace block -15 64 17 container.1 with minecraft:iron_shovel 1
item replace block -15 64 17 container.2 with minecraft:iron_axe 1
item replace block -15 64 17 container.3 with minecraft:oak_log 16
item replace block -15 64 17 container.4 with minecraft:stick 12
item replace block -15 64 17 container.5 with minecraft:creeper_spawn_egg 1
item replace block -15 64 17 container.6 with minecraft:snowball 16
setblock -14 64 19 minecraft:spruce_sign[rotation=0]{front_text:{messages:["HERD + DIG","Wheat for herd","Shovel for dirt","Axe for logs"],has_glowing_text:1b,color:"white"}}
fill -13 64 23 -13 67 23 minecraft:oak_log
fill -9 64 23 -9 67 23 minecraft:oak_log
fill -28 63 -35 -18 63 -27 minecraft:snow_block
fillbiome -32 60 -40 -17 85 -25 minecraft:snowy_plains
fill -28 64 -35 -18 64 -27 minecraft:snow
setblock -25 64 -24 minecraft:command_block{Command:"weather rain",TrackOutput:0b}
setblock -25 65 -24 minecraft:stone_button[face=floor]
setblock -25 64 -23 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SNOW","Cold practice","Clear at next","button"],has_glowing_text:1b,color:"white"}}
setblock -22 64 -24 minecraft:command_block{Command:"weather clear",TrackOutput:0b}
setblock -22 65 -24 minecraft:stone_button[face=floor]
setblock -22 64 -23 minecraft:spruce_sign[rotation=0]{front_text:{messages:["CLEAR SKIES","Resume tour","",""],has_glowing_text:1b,color:"white"}}
fill -20 63 -23 -7 70 -12 minecraft:stone
fill -19 64 -22 -8 68 -13 minecraft:air
fill -9 64 -12 -8 66 -12 minecraft:air
setblock -15 65 -22 minecraft:diamond_ore
setblock -17 64 -19 minecraft:lava
fill -18 64 -20 -16 64 -20 minecraft:polished_andesite
setblock -9 64 -11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DARK MINE","Take pickaxe","Enter with dog","Watch its lamp"],has_glowing_text:1b,color:"white"}}
setblock -11 64 -10 minecraft:barrel[facing=up]{CustomName:"Mine"}
item replace block -11 64 -10 container.0 with minecraft:iron_pickaxe 1
item replace block -11 64 -10 container.1 with minecraft:torch 1
item replace block -11 64 -10 container.2 with minecraft:compass 1

# Create workshop, optional mod kits, and railway
setblock 5 64 18 frenchies:exercise_wheel
setblock 10 63 18 minecraft:yellow_concrete
setblock 17 64 18 minecraft:barrel[facing=west]
setblock 9 64 15 minecraft:barrel[facing=up]{CustomName:"Wheel and logistics tools"}
item replace block 9 64 15 container.0 with create:wrench 1
item replace block 9 64 15 container.1 with frenchies:frenchie_whistle 1
item replace block 9 64 15 container.2 with minecraft:copper_ingot 16
item replace block 9 64 15 container.3 with create:shaft 1
item replace block 9 64 15 container.4 with create:speedometer 1
item replace block 9 64 15 container.5 with create:cogwheel 1
item replace block 9 64 15 container.6 with minecraft:lead 1
setblock 5 64 20 minecraft:spruce_sign[rotation=0]{front_text:{messages:["EXERCISE WHEEL","Whistle on wheel","Watch it turn","Use again to stop"],has_glowing_text:1b,color:"white"}}
setblock 13 64 20 minecraft:spruce_sign[rotation=0]{front_text:{messages:["LOGISTICS","Wrench + crouch","Gold = pickup","Barrel = target"],has_glowing_text:1b,color:"white"}}
setblock 23 64 18 farmersdelight:stove
setblock 23 65 18 farmersdelight:cooking_pot
setblock 22 64 15 minecraft:barrel[facing=up]{CustomName:"Treat kitchen"}
item replace block 22 64 15 container.0 with frenchies:homemade_dog_biscuit 1
item replace block 22 64 15 container.1 with frenchies:chicken_training_treat 1
item replace block 22 64 15 container.2 with frenchies:hearty_dog_stew 1
item replace block 22 64 15 container.3 with minecraft:bowl 8
item replace block 22 64 15 container.4 with minecraft:carrot 12
item replace block 22 64 15 container.5 with minecraft:potato 4
item replace block 22 64 15 container.6 with minecraft:cooked_beef 8
item replace block 22 64 15 container.7 with minecraft:wheat 8
item replace block 22 64 15 container.8 with minecraft:egg 8
item replace block 22 64 15 container.9 with farmersdelight:cooked_chicken_cuts 4
setblock 23 64 20 minecraft:spruce_sign[rotation=0]{front_text:{messages:["TREAT KITCHEN","Ready treats","Ingredients","Heated pot"],has_glowing_text:1b,color:"white"}}
setblock 28 64 15 minecraft:barrel[facing=up]{CustomName:"Dog backpacks"}
item replace block 28 64 15 container.0 with sophisticatedbackpacks:backpack 1
item replace block 28 64 15 container.1 with sophisticatedbackpacks:iron_backpack 1
item replace block 28 64 15 container.2 with minecraft:shears 1
item replace block 28 64 15 container.3 with minecraft:amethyst_shard 4
setblock 28 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["BACKPACK","Equip on dog","Crouch + empty","Shears to remove"],has_glowing_text:1b,color:"white"}}
setblock 33 64 15 minecraft:barrel[facing=up]{CustomName:"Travel supplies"}
item replace block 33 64 15 container.0 with waystones:waystone 2
item replace block 33 64 15 container.1 with waystones:warp_stone 1
setblock 33 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["WAYSTONES","Place and name","both stones","Check pet config"],has_glowing_text:1b,color:"white"}}
fill 47 63 -9 50 63 21 minecraft:smooth_stone
fill 49 64 -8 49 64 20 create:track[shape=zo]
setblock 44 64 15 minecraft:barrel[facing=up]{CustomName:"Train assembly kit"}
item replace block 44 64 15 container.0 with create:track_station 2
item replace block 44 64 15 container.1 with create:railway_casing 3
item replace block 44 64 15 container.2 with create:controls 2
item replace block 44 64 15 container.3 with create:red_seat 1
item replace block 44 64 15 container.4 with create:super_glue 1
item replace block 44 64 15 container.5 with create:schedule 1
item replace block 44 64 15 container.6 with minecraft:lead 1
item replace block 44 64 15 container.7 with minecraft:oak_planks 8
setblock 44 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["CONDUCTOR LINE","Track ready","Stations and cab","in barrel"],has_glowing_text:1b,color:"white"}}

# Naturally generated village shuttle
setblock 40 64 11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["NATURAL VILLAGE","Southeast","Doghouse near","47 / 64 / 80"],has_glowing_text:1b,color:"white"}}
setblock 37 64 11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Visit on foot","or press button","Whistle brings","your dog"],has_glowing_text:1b,color:"white"}}
setblock 40 64 14 minecraft:command_block{Command:"tp @p[distance=..6] 46.5 64 74.5 0 0",TrackOutput:0b}
setblock 40 65 14 minecraft:stone_button[face=floor]
setblock 40 64 15 minecraft:spruce_sign[rotation=0]{front_text:{messages:["VILLAGE","To real kennel","",""],has_glowing_text:1b,color:"white"}}
setblock 46 64 73 minecraft:spruce_sign[rotation=8]{front_text:{messages:["Village kennel","Natural spawn","Button to return",""],has_glowing_text:1b,color:"white"}}
setblock 49 64 72 minecraft:command_block{Command:"tp @p[distance=..6] 0.5 64 6.5 180 0",TrackOutput:0b}
setblock 49 65 72 minecraft:stone_button[face=floor]
setblock 49 64 73 minecraft:spruce_sign[rotation=0]{front_text:{messages:["RETURN","Back to hub","",""],has_glowing_text:1b,color:"white"}}

# Anchor the placed kennel resident and prepare the provider equipment
execute positioned -10 64 -2 as @e[type=frenchies:frenchie,distance=..35,limit=1,sort=nearest] run data merge entity @s {FrenchiePetBed:{dimension:"minecraft:overworld",pos:[I;-10,64,-2]},CustomName:"Biscuit",PersistenceRequired:1b}
execute positioned -10 64 -2 run tp @e[type=frenchies:frenchie,distance=..35,limit=1,sort=nearest] -9.5 64.5 -1.5
setblock 23 64 18 farmersdelight:stove[lit=true]

# Create workshop, optional mod kits, and railway
setblock 5 64 18 frenchies:exercise_wheel[facing=west]
setblock 6 64 18 create:shaft[axis=x]
setblock 7 64 18 create:cogwheel[axis=x]

# Gliding deck and End return trip
setblock 37 64 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["FLIGHT + END","Whistle after","every arrival","Return pad ready"],has_glowing_text:1b,color:"white"}}
setblock 35 64 5 minecraft:command_block{Command:"tp @p[distance=..6] 33.5 86 6.5 90 0",TrackOutput:0b}
setblock 35 65 5 minecraft:stone_button[face=floor]
setblock 35 64 6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["FLIGHT DECK","Winged pack","Double jump","then glide"],has_glowing_text:1b,color:"white"}}
fill 31 85 5 36 85 9 minecraft:spruce_planks
setblock 35 86 8 minecraft:spruce_sign[rotation=8]{front_text:{messages:["GLIDE WEST","Over the field","Double jump",""],has_glowing_text:1b,color:"white"}}
setblock 39 64 5 minecraft:command_block{Command:"execute as @p[distance=..6] in minecraft:the_end run tp @s 100.5 55 1.5 90 0",TrackOutput:0b}
setblock 39 65 5 minecraft:stone_button[face=floor]
setblock 39 64 6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["THE END","Try spacesuit","Call your dog",""],has_glowing_text:1b,color:"white"}}
execute in minecraft:the_end run fill 94 54 -3 103 54 4 minecraft:end_stone_bricks
execute in minecraft:the_end run fill 94 55 -3 103 55 -3 minecraft:iron_bars
execute in minecraft:the_end run fill 94 55 4 103 55 4 minecraft:iron_bars
execute in minecraft:the_end run fill 94 55 -2 94 55 3 minecraft:iron_bars
execute in minecraft:the_end run fill 103 55 -2 103 55 3 minecraft:iron_bars
execute in minecraft:the_end run setblock 101 55 2 minecraft:command_block{Command:"execute as @p[distance=..6] in minecraft:overworld run tp @s 0.5 64 6.5 180 0",TrackOutput:0b}
execute in minecraft:the_end run setblock 101 56 2 minecraft:stone_button[face=floor]
execute in minecraft:the_end run setblock 101 55 1 minecraft:spruce_sign[rotation=8]{front_text:{messages:["HOME","Push the button","to return",""],has_glowing_text:1b,color:"white"}}

# Explorer maps and buried cache
setblock 37 61 27 minecraft:chest{LootTable:"minecraft:chests/buried_treasure"}
setblock 37 62 27 minecraft:sand
setblock 37 63 27 minecraft:sand
setblock 20 64 15 minecraft:barrel[facing=up]{CustomName:"Explorer maps"}
item replace block 20 64 15 container.0 with minecraft:iron_shovel 1
item replace block 20 64 15 container.1 with minecraft:compass 1
execute positioned 20 64 15 run loot replace block 20 64 15 container.3 1 loot fieldday:village_map
execute positioned 20 64 15 run loot replace block 20 64 15 container.4 1 loot fieldday:cache_map
setblock 20 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["MAP DESK","Use map on dog","Go with it to","the marker"],has_glowing_text:1b,color:"white"}}

# Courier outpost and Waystones pair
setblock 29 64 10 minecraft:command_block{Command:"tp @p[distance=..6] 138.5 64 23.5 90 0",TrackOutput:0b}
setblock 29 65 10 minecraft:stone_button[face=floor]
setblock 29 64 11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["COURIER OUTPOST","Use bed first","Take your bundle",""],has_glowing_text:1b,color:"white"}}
setblock 138 63 23 minecraft:polished_andesite
setblock 140 64 22 minecraft:command_block{Command:"tp @p[distance=..6] 0.5 64 6.5 180 0",TrackOutput:0b}
setblock 140 65 22 minecraft:stone_button[face=floor]
setblock 140 64 23 minecraft:spruce_sign[rotation=0]{front_text:{messages:["RETURN","Back to hub","",""],has_glowing_text:1b,color:"white"}}
setblock 137 64 22 minecraft:barrel[facing=up]{CustomName:"Outpost supplies"}
item replace block 137 64 22 container.0 with minecraft:bundle 1
item replace block 137 64 22 container.1 with minecraft:emerald 8
item replace block 137 64 22 container.2 with frenchies:frenchie_whistle 1
setblock 34 64 19 waystones:waystone[half=lower]
setblock 34 65 19 waystones:waystone[half=upper]
setblock 136 64 25 waystones:waystone[half=lower]
setblock 136 65 25 waystones:waystone[half=upper]
setblock 34 64 21 minecraft:spruce_sign[rotation=0]{front_text:{messages:["WAYSTONE A","Activate here","B is at the","courier outpost"],has_glowing_text:1b,color:"white"}}

# Prewired conductor stations, cab, and round-trip schedule
setblock 51 64 0 create:track_station{TargetTrack:{X:-2,Y:0,Z:0},TargetDirection:1b,Ortho:1b,Migrate:{Name:"Kennel Depot"}}
setblock 51 64 16 create:track_station{TargetTrack:{X:-2,Y:0,Z:0},TargetDirection:0b,Ortho:1b,Migrate:{Name:"Pond Halt"}}
setblock 49 65 1 create:small_bogey[axis=z]
setblock 49 65 2 minecraft:oak_planks
setblock 49 66 2 create:red_seat
setblock 49 66 1 create:controls[facing=south]
setblock 49 66 3 create:controls[facing=north]
summon create:super_glue 49.5 65 2.5 {MinX:-0.5d,MinY:0d,MinZ:-1.5d,MaxX:0.5d,MaxY:2d,MaxZ:1.5d}
item replace block 44 64 15 container.8 with create:schedule[create:train_schedule={Cyclic:1b,Entries:[{"Instruction":{"Id":"create:destination","Data":{"Text":"Pond Halt"}},"Conditions":[[{"Id":"create:delay","Data":{"Value":100,"TimeUnit":0}}]]},{"Instruction":{"Id":"create:destination","Data":{"Text":"Kennel Depot"}},"Conditions":[[{"Id":"create:delay","Data":{"Value":100,"TimeUnit":0}}]]}]}]
setblock 44 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["CONDUCTOR LINE","Bound stations","Prebuilt cab","Scheduled loop"],has_glowing_text:1b,color:"white"}}
setblock 47 64 4 minecraft:spruce_sign[rotation=0]{front_text:{messages:["KENNEL DEPOT","Lead dog to seat","Assemble at stop","Schedule on dog"],has_glowing_text:1b,color:"white"}}
setblock 46 64 2 minecraft:spruce_stairs[facing=east]
setblock 47 64 2 minecraft:spruce_stairs[facing=east]
setblock 48 64 2 minecraft:spruce_stairs[facing=east]
setblock 51 64 18 minecraft:spruce_sign[rotation=0]{front_text:{messages:["POND HALT","Train turns here","",""],has_glowing_text:1b,color:"white"}}
data modify storage fieldday:site built set value 1b
