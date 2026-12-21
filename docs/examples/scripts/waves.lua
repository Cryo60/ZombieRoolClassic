function on_game_start(wave, player)
    classic.message("Welcome to ZombieRool Classic!")
end

function on_wave_start(wave, player)
    classic.message("Round " .. wave .. " - " .. classic.enemies() .. " enemies")
end

function on_player_death(wave, player)
    classic.message(player .. " will return next round.")
end
