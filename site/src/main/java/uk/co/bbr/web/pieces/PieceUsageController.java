package uk.co.bbr.web.pieces;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import uk.co.bbr.services.groups.ContestGroupService;
import uk.co.bbr.services.pieces.PieceService;
import uk.co.bbr.services.pieces.sql.dto.PieceUsageRankingSqlDto;
import uk.co.bbr.services.regions.RegionService;
import uk.co.bbr.services.sections.SectionService;
import uk.co.bbr.web.security.annotations.IsBbrPro;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class PieceUsageController {

    private final PieceService pieceService;
    private final SectionService sectionService;
    private final RegionService regionService;
    private final ContestGroupService contestGroupService;

    @IsBbrPro
    @GetMapping("/pieces/USAGE")
    public String pieceUsage(Model model,
                             @RequestParam(value = "yearFrom", required = false) Integer yearFrom,
                             @RequestParam(value = "yearTo", required = false) Integer yearTo,
                             @RequestParam(value = "region", required = false) String regionSlug,
                             @RequestParam(value = "section", required = false) String sectionSlug,
                             @RequestParam(value = "group", required = false) String contestGroupSlug,
                             @RequestParam(value = "pieceType", required = false, defaultValue = "BOTH") String pieceType) {

        List<PieceUsageRankingSqlDto> pieceRankings = this.pieceService.fetchPieceUsageRanking(
                yearFrom, yearTo, regionSlug, sectionSlug, contestGroupSlug, null, pieceType);

        model.addAttribute("PieceRankings", pieceRankings);
        model.addAttribute("Sections", this.sectionService.fetchAll());
        model.addAttribute("Regions", this.regionService.findAll());
        model.addAttribute("ContestGroups", this.contestGroupService.listGroupsStartingWith("ALL").getReturnedGroups());
        model.addAttribute("YearFrom", yearFrom);
        model.addAttribute("YearTo", yearTo);
        model.addAttribute("RegionSlug", regionSlug);
        model.addAttribute("SectionSlug", sectionSlug);
        model.addAttribute("ContestGroupSlug", contestGroupSlug);
        model.addAttribute("PieceType", pieceType);

        return "pieces/piece-usage";
    }

    @IsBbrPro
    @GetMapping(value = "/pieces/USAGE.csv", produces = "text/csv")
    public ResponseEntity<String> pieceUsageCsv(
                             @RequestParam(value = "yearFrom", required = false) Integer yearFrom,
                             @RequestParam(value = "yearTo", required = false) Integer yearTo,
                             @RequestParam(value = "region", required = false) String regionSlug,
                             @RequestParam(value = "section", required = false) String sectionSlug,
                             @RequestParam(value = "group", required = false) String contestGroupSlug,
                             @RequestParam(value = "pieceType", required = false, defaultValue = "BOTH") String pieceType) {

        List<PieceUsageRankingSqlDto> pieceRankings = this.pieceService.fetchPieceUsageRanking(
                yearFrom, yearTo, regionSlug, sectionSlug, contestGroupSlug, null, pieceType);

        StringBuilder csv = new StringBuilder();
        csv.append("Piece,Composer,Year,Set Test,Own Choice,Total\n");

        for (PieceUsageRankingSqlDto ranking : pieceRankings) {
            csv.append(escapeCsv(ranking.getPieceName())).append(",");
            csv.append(escapeCsv(ranking.getPiece().getComposer() != null ? ranking.getPiece().getComposer().getName() : "")).append(",");
            csv.append(escapeCsv(ranking.getPieceYear())).append(",");
            csv.append(ranking.getSetTestCount()).append(",");
            csv.append(ranking.getOwnChoiceCount()).append(",");
            csv.append(ranking.getTotalCount()).append("\n");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Disposition", "attachment; filename=\"piece-usage.csv\"");

        return new ResponseEntity<>(csv.toString(), headers, HttpStatus.OK);
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
