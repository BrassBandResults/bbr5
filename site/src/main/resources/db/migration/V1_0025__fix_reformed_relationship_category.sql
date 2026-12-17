-- Fix swapped category for reformed relationship type
-- "Reformed As" means left band became right band (successor should appear below)
-- The reverse display is "Reformed From" (right band was formed from left band, predecessor appears above)
-- Since there's only one row (reformed-as with reverse_name reformed-from), changing the category fixes both directions
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.reformed-as';
