-- Add category column to band_relationship_type table
ALTER TABLE band_relationship_type ADD category VARCHAR(10) NOT NULL DEFAULT 'same';

-- Add category column to person_relationship_type table
ALTER TABLE person_relationship_type ADD category VARCHAR(10) NOT NULL DEFAULT 'same';
