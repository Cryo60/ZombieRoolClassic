function on_game_start(wave, player)
    classic.message("Bienvenue dans ZombieRool Classic !")
end

function on_wave_start(wave, player)
    classic.message("Manche " .. wave .. " — " .. classic.enemies() .. " ennemis")
end

function on_player_death(wave, player)
    classic.message(player .. " reviendra à la prochaine manche.")
end
