INSERT INTO cities (id, name, state, country_code, is_launch_city, is_active) VALUES
    (1, 'Delhi', 'Delhi', 'IN', TRUE, TRUE),
    (2, 'Noida', 'Uttar Pradesh', 'IN', TRUE, TRUE),
    (3, 'Ghaziabad', 'Uttar Pradesh', 'IN', TRUE, TRUE),
    (4, 'Gurugram', 'Haryana', 'IN', TRUE, TRUE),
    (5, 'Faridabad', 'Haryana', 'IN', TRUE, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO discovery_categories (id, code, label, is_active) VALUES
    (1, 'dating', 'Dating', TRUE),
    (2, 'friendship', 'Friendship', TRUE),
    (3, 'serious_relationship', 'Serious Relationship', TRUE),
    (4, 'roommate', 'Roommate', TRUE),
    (5, 'activity_partner', 'Activity Partner', TRUE),
    (6, 'weekend_partner', 'Weekend Partner', TRUE),
    (7, 'weekend_travel_partner', 'Weekend Travel Partner', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO subscription_plans (id, code, name, price_paise, billing_period, google_play_product_id, is_active) VALUES
    (1, 'free', 'Free', 0, 'none', NULL, TRUE),
    (2, 'premium', 'Premium', 29900, 'monthly', 'vibemitra_premium_monthly', TRUE),
    (3, 'premium_plus', 'Premium Plus', 39900, 'monthly', 'vibemitra_premium_plus_monthly', TRUE)
ON CONFLICT (id) DO NOTHING;