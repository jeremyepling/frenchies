# Creative afternoon and central trailhead
gamerule minecraft:respawn_radius 0
gamerule minecraft:spawn_mobs false
gamerule minecraft:advance_weather false
gamerule minecraft:advance_time false
gamerule minecraft:keep_inventory true
gamerule minecraft:command_block_output false
time set day
weather clear
setworldspawn 0 64 6 180 0
fill -4 63 2 4 63 7 minecraft:smooth_stone
fill -25 63 5 -5 63 6 minecraft:dirt_path
fill 5 63 5 40 63 6 minecraft:dirt_path
fill -1 63 -33 0 63 1 minecraft:dirt_path
fill -1 63 8 0 63 24 minecraft:dirt_path
fill -44 63 23 -2 63 24 minecraft:dirt_path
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
setblock 0 64 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["OPEN YARD","Bones in barrel","Adopt Biscuit","west at kennel"],has_glowing_text:1b,color:"white"},back_text:{messages:["OPEN YARD","Bones in barrel","Adopt Biscuit","west at kennel"],has_glowing_text:1b,color:"white"}}
setblock 2 64 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["N  Agility","E  Fetch / pond","SW  Workshop","SE  Travel"],has_glowing_text:1b,color:"white"},back_text:{messages:["N  Agility","E  Fetch / pond","SW  Workshop","SE  Travel"],has_glowing_text:1b,color:"white"}}
summon minecraft:text_display 1 67.1 3.5 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"FRENCHIE FIELD DAY",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}

# Home meadow. One kennel and a single supply point
place template frenchies:village/plains/doghouse -21 63 -13
setblock -18 64 -13 minecraft:air
setblock -14 64 -10 frenchies:toy_basket
setblock -18 64 -15 minecraft:spruce_sign[rotation=8]{front_text:{messages:["Bone to adopt","Crouch + whistle","on bed to stay","Blow to follow"],has_glowing_text:1b,color:"white"}}
setblock -15 64 -5 minecraft:spruce_sign[rotation=0]{front_text:{messages:["TOY BASKET","Bottle on east","Stay near bed","Watch the nose"],has_glowing_text:1b,color:"white"}}
setblock -15 64 -6 minecraft:barrel[facing=up]{CustomName:"Furniture and leads"}
item replace block -15 64 -6 container.0 with minecraft:bone 32
item replace block -15 64 -6 container.1 with minecraft:lead 6
item replace block -15 64 -6 container.2 with frenchies:dog_bed 1
item replace block -15 64 -6 container.3 with frenchies:feeding_station 1
item replace block -15 64 -6 container.4 with frenchies:toy_basket 1
setblock -13 64 -7 minecraft:barrel[facing=up]{CustomName:"Play kit"}
item replace block -13 64 -7 container.0 with frenchies:bubble_toy 1
item replace block -13 64 -7 container.1 with frenchies:squeaky_toy 1
item replace block -13 64 -7 container.2 with minecraft:slime_spawn_egg 3
item replace block -13 64 -7 container.3 with minecraft:snowball 16
item replace block -13 64 -7 container.4 with minecraft:brush 1
setblock -13 64 -5 minecraft:spruce_sign[rotation=0]{front_text:{messages:["PET MEADOW","Stand, look, use","when dog leans","Use on belly"],has_glowing_text:1b,color:"white"},back_text:{messages:["PET MEADOW","Stand, look, use","when dog leans","Use on belly"],has_glowing_text:1b,color:"white"}}
execute positioned -18 64 -9 as @e[type=frenchies:frenchie,distance=..35,limit=1,sort=nearest] run data merge entity @s {FrenchiePetBed:{dimension:"minecraft:overworld",pos:[I;-18,64,-9]},CustomName:"Biscuit",PersistenceRequired:1b}
execute positioned -18 64 -9 run tp @e[type=frenchies:frenchie,distance=..35,limit=1,sort=nearest] -17.5 64.5 -8.5

# Agility field with seven blocks between stops and open approaches
setblock 4 64 -36 frenchies:agility_hurdle[facing=east]
setblock 4 63 -39 minecraft:yellow_concrete
setblock 11 64 -36 frenchies:agility_hoop[facing=east]
setblock 11 63 -39 minecraft:yellow_concrete
setblock 18 64 -36 frenchies:agility_weave[facing=east]
setblock 18 63 -39 minecraft:yellow_concrete
setblock 25 64 -36 frenchies:agility_ramp[facing=east]
setblock 25 63 -39 minecraft:yellow_concrete
setblock 32 64 -36 frenchies:agility_tunnel[facing=east]
setblock 32 63 -39 minecraft:yellow_concrete
fill 0 63 -38 0 63 -34 minecraft:lime_concrete
fill 36 63 -38 36 63 -34 minecraft:white_concrete
setblock -2 64 -32 minecraft:barrel[facing=up]{CustomName:"Course and spare equipment"}
item replace block -2 64 -32 container.0 with frenchies:agility_baton[minecraft:custom_name="Field Day course",minecraft:custom_data={"frenchies:agility_course":{dimension:"minecraft:overworld",obstacles:[L;1374389387328L,3298534735936L,5222680084544L,7146825433152L,9070970781760L]}}] 1
item replace block -2 64 -32 container.1 with frenchies:agility_baton 1
item replace block -2 64 -32 container.2 with frenchies:agility_hurdle 1
item replace block -2 64 -32 container.3 with frenchies:agility_hoop 1
item replace block -2 64 -32 container.4 with frenchies:agility_weave 1
item replace block -2 64 -32 container.5 with frenchies:agility_ramp 1
item replace block -2 64 -32 container.6 with frenchies:agility_tunnel 1
item replace block -2 64 -32 container.7 with minecraft:oak_planks 16
setblock 0 64 -32 minecraft:spruce_sign[rotation=0]{front_text:{messages:["AGILITY START","Use named baton","on standing dog","Run east >>>"],has_glowing_text:1b,color:"white"},back_text:{messages:["AGILITY START","Use named baton","on standing dog","Run east >>>"],has_glowing_text:1b,color:"white"}}
summon minecraft:text_display 0.5 66 -31.5 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"AGILITY",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}

# Fetch lawn and swimming pond
fill 15 63 -15 15 63 -12 minecraft:white_concrete
setblock 15 64 -10 minecraft:spruce_sign[rotation=0]{front_text:{messages:["0 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
fill 25 63 -15 25 63 -12 minecraft:white_concrete
setblock 25 64 -10 minecraft:spruce_sign[rotation=0]{front_text:{messages:["10 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
fill 35 63 -15 35 63 -12 minecraft:orange_concrete
setblock 35 64 -10 minecraft:spruce_sign[rotation=0]{front_text:{messages:["20 BLOCKS","Fetch lane","",""],has_glowing_text:1b,color:"white"}}
setblock 13 64 -11 minecraft:barrel[facing=up]{CustomName:"Fetch toys"}
item replace block 13 64 -11 container.0 with frenchies:squeaky_toy 1
item replace block 13 64 -11 container.1 with frenchies:squeaky_toy 1
item replace block 13 64 -11 container.2 with frenchies:squeaky_toy 1
item replace block 13 64 -11 container.3 with frenchies:bubble_toy 1
fill 40 57 -19 56 63 -7 minecraft:sand
fill 41 58 -18 55 63 -8 minecraft:water
fill 41 58 -18 41 62 -8 minecraft:sand
fill 42 58 -18 42 61 -8 minecraft:sand
fill 43 58 -18 43 60 -8 minecraft:sand
fill 44 58 -18 44 59 -8 minecraft:sand
setblock 41 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SURFACE SWIM","Throw from dock","Cap + vest","Front paws only"],has_glowing_text:1b,color:"white"}}
setblock 45 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DEEP SWIM","Dive in east","Scuba + 4 paws","Surface for cap"],has_glowing_text:1b,color:"white"}}
setblock 43 64 -6 minecraft:barrel[facing=up]{CustomName:"Dock"}
item replace block 43 64 -6 container.0 with minecraft:oak_boat 1
item replace block 43 64 -6 container.1 with frenchies:squeaky_toy 1
item replace block 43 64 -6 container.2 with minecraft:oak_chest_boat 1
summon minecraft:text_display 16.5 66 -9 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"FETCH  \u2022  0 / 10 / 20",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}

# Travel and bedside supplies, spread along the east path
setblock 18 63 11 minecraft:crafting_table
setblock 19 64 11 minecraft:water_cauldron[level=3]
setblock 20 64 11 minecraft:anvil
setblock 18 64 12 minecraft:barrel[facing=up]{CustomName:"Carrier supplies"}
item replace block 18 64 12 container.0 with frenchies:front_pack 1
item replace block 18 64 12 container.1 with frenchies:winged_front_pack 1
item replace block 18 64 12 container.2 with minecraft:elytra 1
item replace block 18 64 12 container.3 with minecraft:phantom_membrane 1
item replace block 18 64 12 container.4 with minecraft:leather 12
item replace block 18 64 12 container.5 with minecraft:string 12
item replace block 18 64 12 container.6 with minecraft:cyan_dye 4
item replace block 18 64 12 container.7 with minecraft:red_dye 4
item replace block 18 64 12 container.8 with frenchies:frenchie_whistle 1
item replace block 18 64 12 container.9 with minecraft:firework_rocket 16
setblock 18 64 14 minecraft:spruce_sign[rotation=0]{front_text:{messages:["FRONT PACK","Menu: carry dog","Crouch-use air","Menu: put down"],has_glowing_text:1b,color:"white"}}
setblock 24 64 11 minecraft:red_bed[part=foot,facing=east]
setblock 25 64 11 minecraft:red_bed[part=head,facing=east]
setblock 27 64 11 minecraft:barrel[facing=up]{CustomName:"Bed and post office"}
item replace block 27 64 11 container.0 with minecraft:bundle 1
item replace block 27 64 11 container.1 with minecraft:emerald 3
item replace block 27 64 11 container.2 with minecraft:compass 1
item replace block 27 64 11 container.3 with minecraft:recovery_compass 1
item replace block 27 64 11 container.4 with minecraft:clock 1
setblock 24 64 13 minecraft:spruce_sign[rotation=0]{front_text:{messages:["POST + PILLOW","Set spawn in bed","Bundle on dog","Choose Your bed"],has_glowing_text:1b,color:"white"}}
setblock 29 64 11 minecraft:command_block{Command:"time set midnight",TrackOutput:0b}
setblock 29 65 11 minecraft:stone_button[face=floor]
setblock 29 64 12 minecraft:spruce_sign[rotation=0]{front_text:{messages:["NIGHT","Test bed / naps","",""],has_glowing_text:1b,color:"white"}}
setblock 31 64 11 minecraft:command_block{Command:"time set day",TrackOutput:0b}
setblock 31 65 11 minecraft:stone_button[face=floor]
setblock 31 64 12 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DAY","After sleep","",""],has_glowing_text:1b,color:"white"}}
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
execute in minecraft:the_nether run fill -3 63 3 -1 63 5 minecraft:yellow_concrete
execute in minecraft:the_nether run setblock -3 63 4 minecraft:sea_lantern
execute in minecraft:the_nether run setblock -1 63 4 minecraft:sea_lantern
execute in minecraft:the_nether run setblock -2 64 4 minecraft:command_block{Command:"execute as @p[distance=..5] run function fieldday:home",TrackOutput:0b}
execute in minecraft:the_nether run setblock -2 65 4 minecraft:stone_button[face=floor]
execute in minecraft:the_nether run summon minecraft:text_display -1.5 66.3 4.5 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"HOME  \u2022  PRESS BUTTON",transformation:{scale:[1.2f,1.2f,1.2f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}
execute in minecraft:the_nether run fill -3 63 -3 -1 63 -1 minecraft:yellow_concrete
execute in minecraft:the_nether run setblock -3 63 -2 minecraft:sea_lantern
execute in minecraft:the_nether run setblock -1 63 -2 minecraft:sea_lantern
execute in minecraft:the_nether run setblock -2 64 -2 minecraft:command_block{Command:"execute as @p[distance=..5] run function fieldday:home",TrackOutput:0b}
execute in minecraft:the_nether run setblock -2 65 -2 minecraft:stone_button[face=floor]
execute in minecraft:the_nether run summon minecraft:text_display -1.5 66.3 -1.5 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"HOME  \u2022  PRESS BUTTON",transformation:{scale:[1.2f,1.2f,1.2f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}

# Open west pasture, snow garden and below-ground mine
fill -52 64 2 -40 64 2 minecraft:oak_fence
fill -52 64 12 -40 64 12 minecraft:oak_fence
fill -52 64 2 -52 64 12 minecraft:oak_fence
fill -40 64 2 -40 64 12 minecraft:oak_fence
setblock -46 64 2 minecraft:oak_fence_gate[facing=north]
summon minecraft:sheep -49 64 6 {PersistenceRequired:1b}
summon minecraft:cow -45 64 7 {PersistenceRequired:1b}
summon minecraft:sheep -42 64 9 {PersistenceRequired:1b}
setblock -39 64 3 minecraft:barrel[facing=up]{CustomName:"Field supplies"}
item replace block -39 64 3 container.0 with minecraft:wheat 32
item replace block -39 64 3 container.1 with minecraft:iron_shovel 1
item replace block -39 64 3 container.2 with minecraft:iron_axe 1
item replace block -39 64 3 container.3 with minecraft:oak_log 16
item replace block -39 64 3 container.4 with minecraft:stick 12
item replace block -39 64 3 container.5 with minecraft:creeper_spawn_egg 1
item replace block -39 64 3 container.6 with minecraft:snowball 16
setblock -38 64 5 minecraft:spruce_sign[rotation=0]{front_text:{messages:["HERD + DIG","Wheat for herd","Shovel for dirt","Axe for logs"],has_glowing_text:1b,color:"white"}}
fill -37 64 9 -37 67 9 minecraft:oak_log
fill -33 64 9 -33 67 9 minecraft:oak_log
fill -52 63 -43 -42 63 -35 minecraft:snow_block
fillbiome -56 60 -48 -41 85 -33 minecraft:snowy_plains
fill -52 64 -43 -42 64 -35 minecraft:snow
setblock -49 64 -32 minecraft:command_block{Command:"weather rain",TrackOutput:0b}
setblock -49 65 -32 minecraft:stone_button[face=floor]
setblock -49 64 -31 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SNOW","Cold practice","Clear at next","button"],has_glowing_text:1b,color:"white"}}
setblock -46 64 -32 minecraft:command_block{Command:"weather clear",TrackOutput:0b}
setblock -46 65 -32 minecraft:stone_button[face=floor]
setblock -46 64 -31 minecraft:spruce_sign[rotation=0]{front_text:{messages:["CLEAR SKIES","Resume tour","",""],has_glowing_text:1b,color:"white"}}
fill -54 56 -24 -43 60 -15 minecraft:air
setblock -50 57 -24 minecraft:diamond_ore
setblock -52 56 -21 minecraft:lava
fill -53 56 -22 -51 56 -22 minecraft:polished_andesite
fill -45 64 -7 -44 64 -7 minecraft:air
fill -45 63 -7 -44 63 -7 minecraft:stone_brick_stairs[facing=south]
fill -45 63 -8 -44 64 -8 minecraft:air
fill -45 62 -8 -44 62 -8 minecraft:stone_brick_stairs[facing=south]
fill -45 62 -9 -44 64 -9 minecraft:air
fill -45 61 -9 -44 61 -9 minecraft:stone_brick_stairs[facing=south]
fill -45 61 -10 -44 63 -10 minecraft:air
fill -45 60 -10 -44 60 -10 minecraft:stone_brick_stairs[facing=south]
fill -45 60 -11 -44 62 -11 minecraft:air
fill -45 59 -11 -44 59 -11 minecraft:stone_brick_stairs[facing=south]
fill -45 59 -12 -44 61 -12 minecraft:air
fill -45 58 -12 -44 58 -12 minecraft:stone_brick_stairs[facing=south]
fill -45 58 -13 -44 60 -13 minecraft:air
fill -45 57 -13 -44 57 -13 minecraft:stone_brick_stairs[facing=south]
fill -45 57 -14 -44 59 -14 minecraft:air
fill -45 56 -14 -44 56 -14 minecraft:stone_brick_stairs[facing=south]
fill -45 56 -15 -44 58 -15 minecraft:air
fill -45 55 -15 -44 55 -15 minecraft:stone_brick_stairs[facing=south]
fill -45 56 -17 -44 59 -15 minecraft:air
setblock -44 64 -6 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DARK MINE","Take pickaxe","Enter with dog","Watch its lamp"],has_glowing_text:1b,color:"white"}}
setblock -46 64 -5 minecraft:barrel[facing=up]{CustomName:"Mine"}
item replace block -46 64 -5 container.0 with minecraft:iron_pickaxe 1
item replace block -46 64 -5 container.1 with minecraft:torch 1
item replace block -46 64 -5 container.2 with minecraft:compass 1

# Open Create yard. Keep the dog lane between stockpile and receiver clear
fill -52 63 25 -7 63 61 minecraft:smooth_stone
fill -45 63 35 -29 63 37 minecraft:polished_andesite
setblock -42 63 36 minecraft:gold_block
setblock -30 64 36 minecraft:barrel[facing=west]{CustomName:"Receiving barrel"}
setblock -30 64 44 create:depot
setblock -45 64 36 minecraft:dropper[facing=east]{CustomName:"Stockpile"}
item replace block -45 64 36 container.0 with minecraft:copper_ingot[minecraft:custom_name="Yard copper"] 64
item replace block -45 64 36 container.1 with minecraft:copper_ingot[minecraft:custom_name="Yard copper"] 64
item replace block -45 64 36 container.2 with minecraft:copper_ingot[minecraft:custom_name="Yard copper"] 64
item replace block -45 64 36 container.3 with minecraft:copper_ingot[minecraft:custom_name="Yard copper"] 64
setblock -45 65 36 minecraft:stone_button[face=floor]
setblock -40 64 31 minecraft:barrel[facing=up]{CustomName:"Workshop kit"}
item replace block -40 64 31 container.0 with create:wrench 1
item replace block -40 64 31 container.1 with frenchies:frenchie_whistle 1
item replace block -40 64 31 container.2 with minecraft:copper_ingot 16
item replace block -40 64 31 container.3 with create:shaft 1
item replace block -40 64 31 container.4 with create:speedometer 1
item replace block -40 64 31 container.5 with create:cogwheel 1
item replace block -40 64 31 container.6 with minecraft:lead 1
item replace block -40 64 31 container.7 with minecraft:lead 8
item replace block -40 64 31 container.8 with create:hand_crank 1
item replace block -40 64 31 container.9 with frenchies:exercise_wheel 1
setblock -44 64 33 minecraft:spruce_sign[rotation=0]{front_text:{messages:["1  STOCKPILE","Crouch + wrench","your standing dog","near pickup"],has_glowing_text:1b,color:"white"},back_text:{messages:["1  STOCKPILE","Crouch + wrench","your standing dog","near pickup"],has_glowing_text:1b,color:"white"}}
setblock -40 64 33 minecraft:spruce_sign[rotation=0]{front_text:{messages:["2  PICKUP","Use wrench on","the GOLD block","then walk east"],has_glowing_text:1b,color:"white"},back_text:{messages:["2  PICKUP","Use wrench on","the GOLD block","then walk east"],has_glowing_text:1b,color:"white"}}
setblock -31 64 33 minecraft:spruce_sign[rotation=0]{front_text:{messages:["3  RECEIVER","Wrench barrel","on its WEST face","Wrench dog again"],has_glowing_text:1b,color:"white"},back_text:{messages:["3  RECEIVER","Wrench barrel","on its WEST face","Wrench dog again"],has_glowing_text:1b,color:"white"}}
setblock -45 64 39 minecraft:spruce_sign[rotation=0]{front_text:{messages:["4  TEST","Press dropper","Count copper in","receiving barrel"],has_glowing_text:1b,color:"white"},back_text:{messages:["4  TEST","Press dropper","Count copper in","receiving barrel"],has_glowing_text:1b,color:"white"}}
setblock -30 64 46 minecraft:spruce_sign[rotation=0]{front_text:{messages:["ALT. RECEIVER","Create depot","Select top face","to try insertion"],has_glowing_text:1b,color:"white"},back_text:{messages:["ALT. RECEIVER","Create depot","Select top face","to try insertion"],has_glowing_text:1b,color:"white"}}
summon minecraft:text_display -40 67 30 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"STOCKPILE  \u2192  RECEIVING",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}
setblock -45 64 26 frenchies:exercise_wheel[facing=west]
setblock -44 64 26 create:shaft[axis=x]
setblock -43 64 26 create:cogwheel[axis=x]
setblock -45 64 28 minecraft:spruce_sign[rotation=0]{front_text:{messages:["EXERCISE WHEEL","Use whistle here","Watch the shaft","Use again to stop"],has_glowing_text:1b,color:"white"},back_text:{messages:["EXERCISE WHEEL","Use whistle here","Watch the shaft","Use again to stop"],has_glowing_text:1b,color:"white"}}

# Workshop rail. Bound stations and prebuilt, glued, two-way conductor cab
fill -19 63 31 -16 63 61 minecraft:smooth_stone
fill -17 64 32 -17 64 60 create:track[shape=zo]
setblock -20 64 35 minecraft:barrel[facing=up]{CustomName:"Conductor kit"}
item replace block -20 64 35 container.0 with minecraft:lead 8
item replace block -20 64 35 container.1 with create:railway_casing 3
item replace block -20 64 35 container.2 with create:controls 2
item replace block -20 64 35 container.3 with create:red_seat 1
item replace block -20 64 35 container.4 with create:super_glue 1
item replace block -20 64 35 container.5 with create:track_station 2
item replace block -20 64 35 container.6 with minecraft:lead 1
item replace block -20 64 35 container.7 with minecraft:oak_planks 8
setblock -15 64 40 create:track_station{TargetTrack:[I;-2,0,0],TargetDirection:1b,Ortho:1b,Migrate:{Name:"Kennel Depot"}}
setblock -15 64 56 create:track_station{TargetTrack:[I;-2,0,0],TargetDirection:0b,Ortho:1b,Migrate:{Name:"Pond Halt"}}
setblock -17 65 41 create:small_bogey[axis=z]
setblock -17 65 42 minecraft:oak_planks
setblock -17 66 42 create:red_seat
setblock -17 66 41 create:controls[facing=south]
setblock -17 66 43 create:controls[facing=north]
summon create:super_glue -16.5 65 42.5 {From:[-0.5d,0d,-1.5d],To:[0.5d,2d,1.5d]}
item replace block -20 64 35 container.8 with create:schedule[minecraft:custom_name="Depot Loop",create:train_schedule={Cyclic:1b,Entries:[{"Instruction":{"Id":"create:destination","Data":{"Text":"Pond Halt"}},"Conditions":[[{"Id":"create:delay","Data":{"Value":100,"TimeUnit":0}}]]},{"Instruction":{"Id":"create:destination","Data":{"Text":"Kennel Depot"}},"Conditions":[[{"Id":"create:delay","Data":{"Value":100,"TimeUnit":0}}]]}]}]
setblock -19 64 42 minecraft:spruce_stairs[facing=east]
setblock -18 64 42 minecraft:spruce_planks
setblock -22 64 38 minecraft:spruce_sign[rotation=0]{front_text:{messages:["1  BOARD","Lead your dog","Then use the","RED seat with lead"],has_glowing_text:1b,color:"white"},back_text:{messages:["1  BOARD","Lead your dog","Then use the","RED seat with lead"],has_glowing_text:1b,color:"white"}}
setblock -20 64 38 minecraft:spruce_sign[rotation=0]{front_text:{messages:["2  ASSEMBLE","Open Kennel Depot","Enter assembly","Assemble Train"],has_glowing_text:1b,color:"white"},back_text:{messages:["2  ASSEMBLE","Open Kennel Depot","Enter assembly","Assemble Train"],has_glowing_text:1b,color:"white"}}
setblock -14 64 38 minecraft:spruce_sign[rotation=0]{front_text:{messages:["3  DEPART","Use Depot Loop","on seated dog","Empty hand takes it"],has_glowing_text:1b,color:"white"},back_text:{messages:["3  DEPART","Use Depot Loop","on seated dog","Empty hand takes it"],has_glowing_text:1b,color:"white"}}
setblock -15 64 58 minecraft:spruce_sign[rotation=0]{front_text:{messages:["POND HALT","Return leg to","Kennel Depot",""],has_glowing_text:1b,color:"white"},back_text:{messages:["POND HALT","Return leg to","Kennel Depot",""],has_glowing_text:1b,color:"white"}}
summon minecraft:text_display -17 68 40 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"KENNEL DEPOT  \u2022  BOARD HERE",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}
summon minecraft:text_display -15 67 56 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"POND HALT",transformation:{scale:[1.15f,1.15f,1.15f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}

# Kitchen, backpacks and maps by the east field
setblock 26 65 16 farmersdelight:cooking_pot
setblock 25 64 13 minecraft:barrel[facing=up]{CustomName:"Treat kitchen"}
item replace block 25 64 13 container.0 with frenchies:homemade_dog_biscuit 1
item replace block 25 64 13 container.1 with frenchies:chicken_training_treat 1
item replace block 25 64 13 container.2 with frenchies:hearty_dog_stew 1
item replace block 25 64 13 container.3 with minecraft:bowl 8
item replace block 25 64 13 container.4 with minecraft:carrot 12
item replace block 25 64 13 container.5 with minecraft:potato 4
item replace block 25 64 13 container.6 with minecraft:cooked_beef 8
item replace block 25 64 13 container.7 with minecraft:wheat 8
item replace block 25 64 13 container.8 with minecraft:egg 8
item replace block 25 64 13 container.9 with farmersdelight:cooked_chicken_cuts 4
setblock 26 64 18 minecraft:spruce_sign[rotation=0]{front_text:{messages:["TREAT KITCHEN","Ready treats","Ingredients","Heated pot"],has_glowing_text:1b,color:"white"}}
setblock 26 64 16 farmersdelight:stove[lit=true]
setblock 36 64 20 minecraft:barrel[facing=up]{CustomName:"Dog backpacks"}
item replace block 36 64 20 container.0 with sophisticatedbackpacks:backpack 1
item replace block 36 64 20 container.1 with sophisticatedbackpacks:iron_backpack 1
item replace block 36 64 20 container.2 with minecraft:shears 1
item replace block 36 64 20 container.3 with minecraft:amethyst_shard 4
setblock 36 64 22 minecraft:spruce_sign[rotation=0]{front_text:{messages:["BACKPACK","Equip on dog","Main hand empty","Menu: open/remove"],has_glowing_text:1b,color:"white"}}
setblock 41 64 20 minecraft:barrel[facing=up]{CustomName:"Travel supplies"}
item replace block 41 64 20 container.0 with waystones:waystone 2
item replace block 41 64 20 container.1 with waystones:warp_stone 1
setblock 41 64 22 minecraft:spruce_sign[rotation=0]{front_text:{messages:["WAYSTONES","Place and name","both stones","Check pet config"],has_glowing_text:1b,color:"white"}}
setblock 37 61 27 minecraft:chest{LootTable:"minecraft:chests/buried_treasure"}
setblock 37 62 27 minecraft:sand
setblock 37 63 27 minecraft:sand
setblock 20 64 15 minecraft:barrel[facing=up]{CustomName:"Explorer maps"}
item replace block 20 64 15 container.0 with minecraft:iron_shovel 1
item replace block 20 64 15 container.1 with minecraft:compass 1
execute positioned 20 64 15 run loot replace block 20 64 15 container.3 1 loot fieldday:village_map
execute positioned 20 64 15 run loot replace block 20 64 15 container.4 1 loot fieldday:cache_map
setblock 20 64 17 minecraft:spruce_sign[rotation=0]{front_text:{messages:["MAP DESK","Use map on dog","Go with it to","the marker"],has_glowing_text:1b,color:"white"}}

# Village shuttle, flight deck, End observation and outpost
setblock 40 64 11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["NATURAL VILLAGE","Southeast","Doghouse near","47 / 64 / 80"],has_glowing_text:1b,color:"white"}}
setblock 37 64 11 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Visit on foot","or press button","Whistle brings","your dog"],has_glowing_text:1b,color:"white"}}
setblock 40 64 14 minecraft:command_block{Command:"tp @p[distance=..6] 46.5 64 74.5 0 0",TrackOutput:0b}
setblock 40 65 14 minecraft:stone_button[face=floor]
setblock 40 64 15 minecraft:spruce_sign[rotation=0]{front_text:{messages:["VILLAGE","To real kennel","",""],has_glowing_text:1b,color:"white"}}
setblock 46 64 73 minecraft:spruce_sign[rotation=8]{front_text:{messages:["Village kennel","Natural spawn","Button to return",""],has_glowing_text:1b,color:"white"}}
setblock 49 64 72 minecraft:command_block{Command:"tp @p[distance=..6] 0.5 64 6.5 180 0",TrackOutput:0b}
setblock 49 65 72 minecraft:stone_button[face=floor]
setblock 49 64 73 minecraft:spruce_sign[rotation=0]{front_text:{messages:["RETURN","Back to hub","",""],has_glowing_text:1b,color:"white"}}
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
execute in minecraft:the_end run fill 96 54 0 98 54 2 minecraft:yellow_concrete
execute in minecraft:the_end run setblock 96 54 1 minecraft:sea_lantern
execute in minecraft:the_end run setblock 98 54 1 minecraft:sea_lantern
execute in minecraft:the_end run setblock 97 55 1 minecraft:command_block{Command:"execute as @p[distance=..5] run function fieldday:home",TrackOutput:0b}
execute in minecraft:the_end run setblock 97 56 1 minecraft:stone_button[face=floor]
execute in minecraft:the_end run summon minecraft:text_display 97.5 57.3 1.5 {Tags:["fieldday_label"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:"HOME  \u2022  PRESS BUTTON",transformation:{scale:[1.2f,1.2f,1.2f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}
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
data modify storage fieldday:site built set value 1b
