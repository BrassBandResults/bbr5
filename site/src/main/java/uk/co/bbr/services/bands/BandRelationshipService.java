package uk.co.bbr.services.bands;

import uk.co.bbr.services.bands.dao.BandDao;
import uk.co.bbr.services.bands.dao.BandRelationshipDao;
import uk.co.bbr.services.bands.dao.BandRelationshipTypeDao;

import java.util.List;
import java.util.Optional;

public interface BandRelationshipService {

    BandRelationshipTypeDao fetchIsParentOfRelationship();
    BandRelationshipDao createRelationship(BandRelationshipDao relationship);
    BandRelationshipDao createRelationship(BandDao leftBand, BandDao rightBand, BandRelationshipTypeDao relationship);
    List<BandRelationshipDao> fetchRelationshipsForBand(BandDao band);
    List<BandRelationshipDao> fetchParentRelationshipsForBand(BandDao band);
    List<BandRelationshipDao> fetchSiblingRelationshipsForBand(BandDao band);
    List<BandRelationshipDao> fetchChildRelationshipsForBand(BandDao band);
    Optional<BandRelationshipDao> fetchById(Long relationshipId);
    void deleteRelationship(BandRelationshipDao bandRelationship);
    Optional<BandRelationshipTypeDao> fetchTypeById(long relationshipTypeId);
    List<BandRelationshipTypeDao> listTypes();
}
