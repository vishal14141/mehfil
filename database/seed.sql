INSERT INTO user_levels (level, xp_required, title) VALUES
(1, 0, 'Newcomer'),
(2, 100, 'Guest'),
(3, 250, 'Regular'),
(4, 500, 'Host'),
(5, 900, 'Star'),
(6, 1400, 'Icon'),
(7, 2100, 'Legend'),
(8, 3000, 'Royal'),
(9, 4200, 'Crown'),
(10, 5800, 'Mehfil Elite')
ON CONFLICT DO NOTHING;

INSERT INTO daily_rewards (day_index, coins, xp) VALUES
(1, 50, 10), (2, 80, 15), (3, 120, 20), (4, 160, 25),
(5, 220, 30), (6, 300, 40), (7, 500, 80)
ON CONFLICT DO NOTHING;

INSERT INTO vip_memberships (level, name, price_diamonds, benefits) VALUES
(1, 'VIP 1', 50, '{"badge":"VIP 1","entry":"vip_entry","username":"golden","gifts":false,"roomPrivilege":"priority_join"}'),
(2, 'VIP 2', 120, '{"badge":"VIP 2","entry":"vip_entry","username":"golden","gifts":true,"roomPrivilege":"priority_join"}'),
(3, 'VIP 3', 250, '{"badge":"VIP 3","entry":"golden_crown","username":"royal","gifts":true,"roomPrivilege":"mic_priority"}'),
(4, 'VIP 4', 450, '{"badge":"VIP 4","entry":"diamond_entry","username":"royal","gifts":true,"roomPrivilege":"mic_priority"}'),
(5, 'VIP 5', 800, '{"badge":"VIP 5","entry":"royal_entry","username":"animated","gifts":true,"roomPrivilege":"owner_lounge"}')
ON CONFLICT DO NOTHING;

INSERT INTO achievements (id, name, description, xp_reward, coin_reward) VALUES
('first_login', 'First Night', 'Sign in to MEHFIL for the first time', 20, 50),
('first_adda', 'Host Energy', 'Create your first Adda', 40, 80),
('first_gift', 'Generous Heart', 'Send your first gift', 30, 40),
('first_friend', 'New Circle', 'Add your first friend', 25, 30),
('level_5', 'Rising Star', 'Reach user level 5', 80, 150),
('vip_member', 'Velvet Rope', 'Activate any VIP membership', 60, 100)
ON CONFLICT DO NOTHING;

INSERT INTO gifts (id, name, image_key, animation_key, price, category, rarity, vip_required) VALUES
('rose', 'Rose', 'gift_rose', 'gift_rose', 10, 'basic', 'common', 0),
('chai', 'Masala Chai', 'gift_chai', 'gift_chai', 15, 'basic', 'common', 0),
('heart', 'Velvet Heart', 'gift_heart', 'gift_heart', 40, 'love', 'rare', 0),
('bouquet', 'Midnight Bouquet', 'gift_bouquet', 'gift_bouquet', 80, 'love', 'rare', 0),
('crown', 'Royal Crown', 'gift_crown', 'gift_crown', 200, 'royal', 'epic', 0),
('throne', 'Golden Throne', 'gift_throne', 'gift_throne', 350, 'royal', 'epic', 1),
('diamond', 'Blue Diamond', 'gift_diamond', 'gift_diamond', 500, 'diamond', 'legendary', 0),
('necklace', 'Star Necklace', 'gift_necklace', 'gift_necklace', 750, 'luxury', 'legendary', 2),
('yacht', 'Night Yacht', 'gift_yacht', 'gift_yacht', 1200, 'luxury', 'mythic', 3),
('phoenix', 'Phoenix Burst', 'gift_phoenix', 'gift_phoenix', 900, 'special', 'mythic', 0),
('diya', 'Festival Diya', 'gift_diya', 'gift_diya', 60, 'seasonal', 'rare', 0)
ON CONFLICT DO NOTHING;

INSERT INTO entry_effects (id, name, category, rarity, unlock_requirement, price, animation_key, preview_key) VALUES
('royal_entry', 'Royal Entry', 'Royal Entry', 'legendary', 'VIP 5 or purchase', 800, 'entry_royal', 'entry_royal'),
('diamond_entry', 'Diamond Entry', 'Diamond Entry', 'epic', 'VIP 4 or purchase', 500, 'entry_diamond', 'entry_diamond'),
('fire_entry', 'Fire Entry', 'Fire Entry', 'rare', 'Level 4 or purchase', 220, 'entry_fire', 'entry_fire'),
('lightning_entry', 'Lightning Entry', 'Lightning Entry', 'rare', 'Level 5 or purchase', 260, 'entry_lightning', 'entry_lightning'),
('neon_entry', 'Neon Entry', 'Neon Entry', 'rare', 'Level 3 or purchase', 180, 'entry_neon', 'entry_neon'),
('cosmic_entry', 'Cosmic Entry', 'Cosmic Entry', 'epic', 'Level 7 or purchase', 420, 'entry_cosmic', 'entry_cosmic'),
('golden_crown', 'Golden Crown Entry', 'Golden Crown Entry', 'legendary', 'VIP 3 or purchase', 640, 'entry_crown', 'entry_crown'),
('vip_entry', 'VIP Entry', 'VIP Entry', 'epic', 'Any VIP membership', 0, 'entry_vip', 'entry_vip')
ON CONFLICT DO NOTHING;

INSERT INTO chat_effects (id, name, kind, rarity, unlock_requirement, price, preview_key) VALUES
('golden_username', 'Golden Username', 'username', 'rare', 'VIP 1 or purchase', 120, 'fx_gold_name'),
('royal_username', 'Royal Username', 'username', 'epic', 'VIP 3 or purchase', 240, 'fx_royal_name'),
('neon_username', 'Neon Username', 'username', 'rare', 'Level 4 or purchase', 150, 'fx_neon_name'),
('animated_username', 'Animated Username', 'username', 'legendary', 'VIP 5 or purchase', 400, 'fx_anim_name'),
('premium_bubble', 'Premium Chat Bubble', 'bubble', 'rare', 'Purchase', 90, 'fx_premium_bubble'),
('diamond_bubble', 'Diamond Chat Bubble', 'bubble', 'epic', 'Purchase', 220, 'fx_diamond_bubble'),
('fire_bubble', 'Fire Chat Bubble', 'bubble', 'epic', 'Purchase', 200, 'fx_fire_bubble'),
('rainbow_bubble', 'Rainbow Chat Bubble', 'bubble', 'legendary', 'Purchase', 320, 'fx_rainbow_bubble'),
('vip_message', 'VIP Messages', 'highlight', 'epic', 'Any VIP membership', 0, 'fx_vip_msg'),
('animated_bg', 'Animated Chat Background', 'background', 'rare', 'Purchase', 160, 'fx_anim_bg')
ON CONFLICT DO NOTHING;

INSERT INTO shop_products (id, name, description, price, category, image_key) VALUES
('upgrade_logo', 'Upgrade Logo & Poster', 'Unlock premium logo and poster frames for this Adda.', 180, 'customize', 'shop_logo'),
('upgrade_adda', 'Upgrade Adda', 'Raise Adda level and unlock a higher member capacity.', 400, 'upgrade', 'shop_upgrade'),
('customize_adda', 'Customize Adda', 'Apply a royal theme, gold trim, and custom topic chips.', 220, 'customize', 'shop_theme'),
('adda_lock', 'Adda Lock', 'Enable password protection for private gatherings.', 150, 'privacy', 'shop_lock'),
('unique_adda_id', 'Unique Adda ID', 'Claim a shorter signature Adda ID.', 600, 'identity', 'shop_id'),
('pin_top', 'Pin in Top', 'Pin this Adda on discovery for 24 hours.', 300, 'visibility', 'shop_pin')
ON CONFLICT DO NOTHING;
