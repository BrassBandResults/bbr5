package uk.co.bbr.web.bands;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import uk.co.bbr.services.bands.BandRelationshipService;
import uk.co.bbr.services.bands.BandService;
import uk.co.bbr.services.bands.dao.BandDao;
import uk.co.bbr.services.bands.dao.BandRelationshipDao;
import uk.co.bbr.services.bands.dao.BandRelationshipTypeDao;
import uk.co.bbr.services.framework.NotFoundException;
import uk.co.bbr.web.security.annotations.IsBbrMember;

import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class BandRelationshipsController {

    private final BandService bandService;
    private final BandRelationshipService bandRelationshipService;

    private static final String REDIRECT_TO_BAND_RELATIONSHIPS = "redirect:/bands/{bandSlug}/edit-relationships";

    @IsBbrMember
    @GetMapping("/bands/{bandSlug:[\\-_a-z\\d]{2,}}/edit-relationships")
    public String bandRelationshipsEdit(Model model, @PathVariable("bandSlug") String bandSlug) {
        Optional<BandDao> band = this.bandService.fetchBySlug(bandSlug);
        if (band.isEmpty()) {
            throw NotFoundException.bandNotFoundBySlug(bandSlug);
        }

        List<BandRelationshipDao> relationships = this.bandRelationshipService.fetchRelationshipsForBand(band.get());
        List<BandRelationshipTypeDao> relationshipTypes = this.bandRelationshipService.listTypes();

        model.addAttribute("Band", band.get());
        model.addAttribute("BandRelationships", relationships);
        model.addAttribute("ParentRelationships", this.bandRelationshipService.fetchParentRelationshipsForBand(band.get()));
        model.addAttribute("SiblingRelationships", this.bandRelationshipService.fetchSiblingRelationshipsForBand(band.get()));
        model.addAttribute("ChildRelationships", this.bandRelationshipService.fetchChildRelationshipsForBand(band.get()));
        model.addAttribute("RelationshipTypes", relationshipTypes);
        return "bands/band-relationships";
    }



    @IsBbrMember
    @GetMapping("/bands/{bandSlug:[\\-_a-z\\d]{2,}}/edit-relationships/{relationshipId:\\d+}/delete")
    public String bandRelationshipsDelete(@PathVariable("bandSlug") String bandSlug, @PathVariable("relationshipId") Long relationshipId) {
        Optional<BandDao> band = this.bandService.fetchBySlug(bandSlug);
        if (band.isEmpty()) {
            throw NotFoundException.bandNotFoundBySlug(bandSlug);
        }

        Optional<BandRelationshipDao> relationship = this.bandRelationshipService.fetchById(relationshipId);
        if (relationship.isEmpty()) {
            throw NotFoundException.relationshipNotFoundById(relationshipId);
        }

        this.bandRelationshipService.deleteRelationship(relationship.get());

        return REDIRECT_TO_BAND_RELATIONSHIPS;
    }

    @IsBbrMember
    @PostMapping("/bands/{bandSlug:[\\-_a-z\\d]{2,}}/edit-relationships/add")
    public String bandRelationshipsCreate(@PathVariable("bandSlug") String bandSlug, @RequestParam("RightBandSlug") String rightBandSlug,
                                                                                     @RequestParam(name="RightBandName",required=false) String rightBandName,
                                                                                     @RequestParam("RelationshipTypeId") String relationshipTypeId,
                                                                                     @RequestParam(name="Direction",required=false) String direction) {
        Optional<BandDao> currentBand = this.bandService.fetchBySlug(bandSlug);
        if (currentBand.isEmpty()) {
            throw NotFoundException.bandNotFoundBySlug(bandSlug);
        }

        Optional<BandDao> otherBand = this.bandService.fetchBySlug(rightBandSlug);
        if (otherBand.isEmpty()) {
            throw NotFoundException.bandNotFoundBySlug(rightBandSlug);
        }

        String otherBandName = (rightBandName == null || rightBandName.strip().length() == 0) ? otherBand.get().getName() : rightBandName.strip();

        Optional<BandRelationshipTypeDao> relationshipType = this.bandRelationshipService.fetchTypeById(Long.parseLong(relationshipTypeId));
        if (relationshipType.isEmpty()) {
            throw NotFoundException.bandRelationshipTypeNotFoundById(relationshipTypeId);
        }

        BandRelationshipDao newRelationship = new BandRelationshipDao();
        newRelationship.setRelationship(relationshipType.get());

        if ("reverse".equalsIgnoreCase(direction)) {
            newRelationship.setLeftBand(otherBand.get());
            newRelationship.setLeftBandName(otherBandName);
            newRelationship.setRightBand(currentBand.get());
            newRelationship.setRightBandName(currentBand.get().getName());
        } else {
            newRelationship.setLeftBand(currentBand.get());
            newRelationship.setLeftBandName(currentBand.get().getName());
            newRelationship.setRightBand(otherBand.get());
            newRelationship.setRightBandName(otherBandName);
        }

        this.bandRelationshipService.createRelationship(newRelationship);

        return REDIRECT_TO_BAND_RELATIONSHIPS;
    }
}

