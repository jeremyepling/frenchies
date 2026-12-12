execute unless data storage fieldday:site {ticket0:1b} unless loaded 4 64 8 store success storage fieldday:site ticket0 byte 1 run forceload add 4 8
execute unless data storage fieldday:site {ticket1:1b} unless loaded 23 64 8 store success storage fieldday:site ticket1 byte 1 run forceload add 23 8
execute unless data storage fieldday:site {ticket2:1b} unless loaded -52 64 -42 store success storage fieldday:site ticket2 byte 1 run forceload add -52 -42
execute unless data storage fieldday:site {ticket3:1b} unless loaded -46 64 -42 store success storage fieldday:site ticket3 byte 1 run forceload add -46 -42
execute unless data storage fieldday:site {ticket4:1b} unless loaded -52 64 -30 store success storage fieldday:site ticket4 byte 1 run forceload add -52 -30
execute unless data storage fieldday:site {ticket5:1b} unless loaded -46 64 -30 store success storage fieldday:site ticket5 byte 1 run forceload add -46 -30
execute if loaded 4 64 8 if loaded 23 64 8 if loaded -52 64 -42 if loaded -46 64 -42 if loaded -52 64 -30 if loaded -46 64 -30 run function fieldday:place_stations
execute unless data storage fieldday:site mail_snow_v1 run schedule function fieldday:install_stations 1s replace
