# Release only forceload tickets this fixture acquires. Wait until all three sites are ready.
execute unless data storage fieldday:site mail_snow_v1 run function fieldday:load_stations
