# This function runs once. Never replace existing player builds or refill a used barrel.
setblock 23 64 8 frenchies:mailbox[facing=west]{Owner:OWNER_UUID,MailboxId:BOX_UUID} keep
setblock 4 64 8 minecraft:barrel[facing=up]{CustomName:"Outgoing packages",Items:[{Slot:0b,id:"minecraft:bundle",count:1,components:{"minecraft:custom_name":"Orchard delivery","minecraft:bundle_contents":[{id:"minecraft:apple",count:3}]}},{Slot:1b,id:"minecraft:bundle",count:1,components:{"minecraft:custom_name":"Mine delivery","minecraft:bundle_contents":[{id:"minecraft:amethyst_shard",count:2}]}}]} keep
setblock 4 64 9 minecraft:spruce_sign[rotation=0]{front_text:{messages:["DISPATCH","Take a bundle","Use it on","your Frenchie"],has_glowing_text:1b,color:"white"},back_text:{messages:["DISPATCH","Take a bundle","Use it on","your Frenchie"],has_glowing_text:1b,color:"white"}} keep
setblock 23 64 9 minecraft:spruce_sign[rotation=0]{front_text:{messages:["YOUR MAILBOX","Choose your","mailbox. Open","to collect."],has_glowing_text:1b,color:"white"},back_text:{messages:["YOUR MAILBOX","Choose your","mailbox. Open","to collect."],has_glowing_text:1b,color:"white"}} keep
setblock 2 64 8 minecraft:command_block{Command:"execute as @p[distance=..5] run function fieldday:snow",TrackOutput:0b} keep
setblock 2 65 8 minecraft:stone_button[face=floor] keep
setblock 2 64 9 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SNOW GARDEN","Button to visit","Whistle to call","your Frenchie"],has_glowing_text:1b,color:"white"},back_text:{messages:["SNOW GARDEN","Button to visit","Whistle to call","your Frenchie"],has_glowing_text:1b,color:"white"}} keep
fillbiome -56 60 -48 -41 85 -33 minecraft:snowy_plains
fill -53 68 -44 -48 68 -39 minecraft:spruce_slab[type=top] keep
fill -53 64 -44 -53 67 -44 minecraft:spruce_fence keep
fill -48 64 -44 -48 67 -44 minecraft:spruce_fence keep
setblock -50 64 -38 minecraft:spruce_sign[rotation=0]{front_text:{messages:["SNOW SHELTER","Compare cover","with open sky","to the east"],has_glowing_text:1b,color:"white"},back_text:{messages:["SNOW SHELTER","Compare cover","with open sky","to the east"],has_glowing_text:1b,color:"white"}} keep
setblock -43 64 -32 minecraft:command_block{Command:"weather thunder 120s",TrackOutput:0b} keep
setblock -43 65 -32 minecraft:stone_button[face=floor] keep
setblock -43 64 -31 minecraft:spruce_sign[rotation=0]{front_text:{messages:["THUNDER","Compare storm","and snow","Clear to stop"],has_glowing_text:1b,color:"white"},back_text:{messages:["THUNDER","Compare storm","and snow","Clear to stop"],has_glowing_text:1b,color:"white"}} keep
setblock -40 64 -32 minecraft:command_block{Command:"execute as @p[distance=..5] run function fieldday:home",TrackOutput:0b} keep
setblock -40 65 -32 minecraft:stone_button[face=floor] keep
setblock -40 64 -31 minecraft:spruce_sign[rotation=0]{front_text:{messages:["TRAILHEAD","Return home","Dispatch barrel","near spawn"],has_glowing_text:1b,color:"white"},back_text:{messages:["TRAILHEAD","Return home","Dispatch barrel","near spawn"],has_glowing_text:1b,color:"white"}} keep
data modify storage fieldday:site mail_snow_v1 set value 1b
execute if data storage fieldday:site {ticket0:1b} run forceload remove 4 8
data remove storage fieldday:site ticket0
execute if data storage fieldday:site {ticket1:1b} run forceload remove 23 8
data remove storage fieldday:site ticket1
execute if data storage fieldday:site {ticket2:1b} run forceload remove -52 -42
data remove storage fieldday:site ticket2
execute if data storage fieldday:site {ticket3:1b} run forceload remove -46 -42
data remove storage fieldday:site ticket3
execute if data storage fieldday:site {ticket4:1b} run forceload remove -52 -30
data remove storage fieldday:site ticket4
execute if data storage fieldday:site {ticket5:1b} run forceload remove -46 -30
data remove storage fieldday:site ticket5
