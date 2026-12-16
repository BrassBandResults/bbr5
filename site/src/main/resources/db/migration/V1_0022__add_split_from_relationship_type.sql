-- Add "Split From" relationship type if it doesn't already exist
-- "Split From" means: Band A was created by splitting off from Band B
-- Reverse "Split Into" means: Band B split into (created) Band A
-- Conditional insert ensures this works for both fresh databases (where V1_0002 may have already added it)
-- and existing databases that are missing it

INSERT INTO band_relationship_type (updated_by, created_by, name, reverse_name)
SELECT 'owner', 'owner', 'relationship.band.split-from', 'relationship.band.split-into'
WHERE NOT EXISTS (SELECT 1 FROM band_relationship_type WHERE name = 'relationship.band.split-from');

-- Fix reverse name if it exists with a different value (e.g. from V1_0002 which used 'has-parent-of')
UPDATE band_relationship_type
SET reverse_name = 'relationship.band.split-into', updated = CURRENT_TIMESTAMP, updated_by = 'owner'
WHERE name = 'relationship.band.split-from' AND reverse_name <> 'relationship.band.split-into';
