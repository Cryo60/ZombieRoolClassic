-- Copy to <world>/zombierool_classic/scripts/, then /zrc reload.
-- Optional setup, outside a running match:
-- classic.configure_trap(100, 65, 200, 7, 10, 30, 30)

function on_wave_start(wave, player)
    if wave == 5 then
        for _, name in ipairs(classic.players()) do
            classic.grant_perk(name, "mule_kick")
        end
    end
end

function on_player_death(wave, player)
    classic.message(player .. " a été éliminé à la manche " .. wave)
end

-- Examples to use inside your own callbacks (they are not executed here):
-- classic.give(player, "retro_rifle")
-- classic.set_weapon_tier(player, 3) -- free tier 3 reward on held weapon
-- classic.grant_perk(player, "phd_flopper")
-- classic.activate_bonus("max_ammo") -- ammunition and durability
-- classic.ammo_bag(player)
-- classic.unlock_channel(2)
-- classic.activate_trap(player, 100, 65, 200) -- paid activation, player owns it
-- local trap = classic.trap(100, 65, 200)
-- local weapon = classic.weapon(player, 1) -- first slot; nil if empty
