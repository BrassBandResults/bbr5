-- Seed category data for band relationship types
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.is-parent-of';
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.is-senior-band-to';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.has-parent-of';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.has-senior-band-of';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.was-subsumed-into';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.split-from';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.is-scratch-band-from';
UPDATE band_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.reformed-as';
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.split-into';
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.has-scratch-band';
UPDATE band_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.band.reformed-from';

-- Seed category data for person relationship types
UPDATE person_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-father-of';
UPDATE person_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-mother-of';
UPDATE person_relationship_type SET category = 'below', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-grandparent-of';
UPDATE person_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-child-of';
UPDATE person_relationship_type SET category = 'above', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-grandchild-of';
UPDATE person_relationship_type SET category = 'same', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-brother-of';
UPDATE person_relationship_type SET category = 'same', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-sister-of';
UPDATE person_relationship_type SET category = 'same', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-sibling-of';
UPDATE person_relationship_type SET category = 'same', updated = CURRENT_TIMESTAMP, updated_by = 'owner' WHERE name = 'relationship.person.is-married-to';
