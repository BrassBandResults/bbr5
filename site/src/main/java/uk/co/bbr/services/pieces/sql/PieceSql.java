package uk.co.bbr.services.pieces.sql;

import jakarta.persistence.EntityManager;
import lombok.experimental.UtilityClass;
import uk.co.bbr.services.framework.sql.SqlExec;
import uk.co.bbr.services.pieces.sql.dto.BestPieceSqlDto;
import uk.co.bbr.services.pieces.sql.dto.OwnChoiceUsagePieceSqlDto;
import uk.co.bbr.services.pieces.sql.dto.PieceSqlDto;
import uk.co.bbr.services.pieces.sql.dto.PieceUsageCountSqlDto;
import uk.co.bbr.services.pieces.sql.dto.PiecesPerSectionSqlDto;
import uk.co.bbr.services.pieces.sql.dto.PieceUsageRankingSqlDto;
import uk.co.bbr.services.pieces.sql.dto.SetTestUsagePieceSqlDto;

import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class PieceSql {

    private static final String PIECE_OWN_CHOICE_SQL = """
            SELECT e.date_of_event, e.date_resolution, c.slug, c.name as contest_name, r.band_name as competed_as, b.name as band_name, b.slug as band_slug, r.result_position, r.result_position_type, r.result_award, r.id as result_id, e.id as event_id, reg.country_code, reg.name as region_name
            FROM contest_result_test_piece rt
                INNER JOIN contest_result r ON r.id = rt.contest_result_id
                INNER JOIN contest_event e ON e.id = r.contest_event_id
                INNER JOIN contest c ON c.id = e.contest_id
                INNER JOIN band b ON b.id = r.band_id
                INNER JOIN region reg ON reg.id = b.region_id
            WHERE rt.piece_id = ?1
            ORDER BY e.date_of_event DESC, c.name DESC""";

    public static List<OwnChoiceUsagePieceSqlDto> selectOwnChoicePieceUsage(EntityManager entityManager, Long pieceId) {
        return SqlExec.execute(entityManager, PIECE_OWN_CHOICE_SQL, pieceId, OwnChoiceUsagePieceSqlDto.class);
    }

    private static final String PIECE_SET_TEST_SQL = """
            SELECT e.date_of_event, e.date_resolution, c.slug, c.name as contest_name, r.band_name as competed_as, b.name as band_name , b.slug as band_slug, r.result_position, r.result_position_type, r.result_award, r.id as result_id, e.id as event_id, reg.country_code, reg.name as region_name
            FROM contest_event_test_piece et
                INNER JOIN contest_event e ON e.id = et.contest_event_id
                INNER JOIN contest c ON c.id = e.contest_id
                LEFT OUTER JOIN contest_result r ON r.contest_event_id = e.id AND r.result_position = 1 AND r.result_position_type = 'R'
                LEFT OUTER JOIN band b ON b.id = r.band_id
                LEFT OUTER JOIN region reg ON reg.id = b.region_id
            WHERE et.piece_id = ?1
            ORDER BY e.date_of_event DESC, c.name DESC""";

    public static List<SetTestUsagePieceSqlDto> selectSetTestPieceUsage(EntityManager entityManager, Long pieceId) {
        return SqlExec.execute(entityManager, PIECE_SET_TEST_SQL, pieceId, SetTestUsagePieceSqlDto.class);
    }

                private static final String PIECES_USAGE_COUNT_BY_PREFIX_SQL = """
            SELECT p.id,
                   (SELECT count(*) FROM contest_event_test_piece e WHERE e.piece_id = p.id) as set_test_count,
                   (SELECT count(*) FROM contest_result_test_piece r WHERE r.piece_id = p.id) as own_choice_count
            FROM piece p
            WHERE UPPER(p.name) LIKE ?1
            ORDER BY p.id""";

    public static List<PieceUsageCountSqlDto> selectPieceUsageCounts(EntityManager entityManager, String prefix) {
        return SqlExec.execute(entityManager, PIECES_USAGE_COUNT_BY_PREFIX_SQL, prefix + "%", PieceUsageCountSqlDto.class);
    }

    private static final String ALL_PIECES_USAGE_COUNT_SQL = """
            SELECT p.id,
                    (SELECT count(*) FROM contest_event_test_piece e WHERE e.piece_id = p.id) as set_test_count,
                   (SELECT count(*) FROM contest_result_test_piece r WHERE r.piece_id = p.id) as own_choice_count
            FROM piece p
            ORDER BY p.id""";

    public static List<PieceUsageCountSqlDto> selectAllPieceUsageCounts(EntityManager entityManager) {
        return SqlExec.execute(entityManager, ALL_PIECES_USAGE_COUNT_SQL, PieceUsageCountSqlDto.class);
    }

    private static final String PIECES_USAGE_COUNT_FOR_NUMBERS_SQL = """
            SELECT p.id,
                   (SELECT count(*) FROM contest_event_test_piece e WHERE e.piece_id = p.id) as set_test_count,
                   (SELECT count(*) FROM contest_result_test_piece r WHERE r.piece_id = p.id) as own_choice_count
            FROM piece p
            WHERE p.name LIKE '0%'
            OR p.name LIKE '1%'
            OR p.name LIKE '2%'
            OR p.name LIKE '3%'
            OR p.name LIKE '4%'
            OR p.name LIKE '5%'
            OR p.name LIKE '6%'
            OR p.name LIKE '7%'
            OR p.name LIKE '8%'
            OR p.name LIKE '9%'
            ORDER BY p.id""";

    public static List<PieceUsageCountSqlDto> selectNumbersPieceUsageCounts(EntityManager entityManager) {
        return SqlExec.execute(entityManager, PIECES_USAGE_COUNT_FOR_NUMBERS_SQL, PieceUsageCountSqlDto.class);
    }

    private static final String SUCCESSFUL_OWN_CHOICE_SQL = """
            SELECT r.result_position, p.slug as piece_slug, p.name as piece_name, p.piece_year, comp.surname as composer_surname, comp.first_names as composer_first_names, comp.suffix as composer_suffix, comp.slug as composer_slug, a.surname as arranger_surname, a.first_names as arranger_first_names, a.suffix as arranger_suffix, a.slug as arranger_slug
            FROM contest_result r
                INNER JOIN contest_result_test_piece rp ON rp.contest_result_id = r.id
                INNER JOIN piece p ON p.id = rp.piece_id
                INNER JOIN contest_event e ON e.id = r.contest_event_id
                INNER JOIN contest c ON c.id = e.contest_id
                LEFT OUTER JOIN person comp ON comp.id = p.composer_id
                LEFT OUTER JOIN person a ON a.id = p.arranger_id
            WHERE r.result_position < 4
              AND r.result_position_type = 'R'
              AND c.name NOT LIKE '%Whit Friday%'""";
    public static List<BestPieceSqlDto> mostSuccessfulOwnChoice(EntityManager entityManager) {
        return SqlExec.execute(entityManager, SUCCESSFUL_OWN_CHOICE_SQL, BestPieceSqlDto.class);
    }

    private static final String PIECES_FOR_SECTION_SQL = """
            WITH set_test AS (SELECT p.slug as piece_slug
                FROM piece p
                INNER JOIN contest_event_test_piece cetp on p.id = cetp.piece_id
                INNER JOIN contest_event ce on cetp.contest_event_id = ce.id
                INNER JOIN contest c on ce.contest_id = c.id
                INNER JOIN section s on c.section_id = s.id
                WHERE s.slug = ?1
                AND YEAR(ce.date_of_event) >= 1990
                GROUP BY p.slug)
            SELECT p.slug as piece_slug, p.name as piece_name, p.piece_year, comp.surname as composer_surname, comp.first_names as composer_first_names, comp.suffix as composer_suffix, comp.slug as composer_slug, a.surname as arranger_surname, a.first_names as arranger_first_names, a.suffix as arranger_suffix, a.slug as arranger_slug,
               (SELECT count(*) FROM contest_event_test_piece cetp WHERE p.id = cetp.piece_id) as set_test_count,
               (SELECT count(*) FROM contest_result_test_piece crtp WHERE p.id = crtp.piece_id) as own_choice_count
            FROM piece p
             LEFT OUTER JOIN person comp ON comp.id = p.composer_id
             LEFT OUTER JOIN person a ON a.id = p.arranger_id
            WHERE p.slug IN (SELECT piece_slug FROM set_test)
            ORDER BY 12""";

    public static List<PiecesPerSectionSqlDto> piecesForSection(EntityManager entityManager, String sectionSlug) {
        return SqlExec.execute(entityManager, PIECES_FOR_SECTION_SQL, sectionSlug, PiecesPerSectionSqlDto.class);
    }

    private static final String UNUSED_PIECES_SQL = """
        SELECT p.slug as piece_slug, p.name as piece_name, p.piece_year, comp.surname as composer_surname, comp.first_names as composer_first_names, comp.suffix as composer_suffix, comp.slug as composer_slug, a.surname as arranger_surname, a.first_names as arranger_first_names, a.suffix as arranger_suffix, a.slug as arranger_slug
        FROM piece p
        LEFT OUTER JOIN person comp ON comp.id = p.composer_id
        LEFT OUTER JOIN person a ON a.id = p.arranger_id
        WHERE NOT EXISTS (SELECT * FROM contest_event_test_piece WHERE piece_id = p.id)
          AND NOT EXISTS (SELECT * FROM contest_result_test_piece WHERE piece_id = p.id)""";
    public static List<PieceSqlDto> selectUnusedPieces(EntityManager entityManager) {
        return SqlExec.execute(entityManager, UNUSED_PIECES_SQL, PieceSqlDto.class);
    }

    public static List<PieceUsageRankingSqlDto> selectPieceUsageRanking(EntityManager entityManager,
                                                                          Integer yearFrom,
                                                                          Integer yearTo,
                                                                          String regionSlug,
                                                                          String sectionSlug,
                                                                          String contestGroupSlug,
                                                                          String contestSlug,
                                                                          String pieceType) {
        List<Object> parameters = new ArrayList<>();
        StringBuilder whereConditions = new StringBuilder();

        // Build WHERE conditions with parameterized placeholders
        if (yearFrom != null) {
            whereConditions.append(" AND YEAR(ce.date_of_event) >= ?");
            parameters.add(yearFrom);
        }
        if (yearTo != null) {
            whereConditions.append(" AND YEAR(ce.date_of_event) <= ?");
            parameters.add(yearTo);
        }
        if (regionSlug != null && !regionSlug.isEmpty()) {
            whereConditions.append(" AND reg.slug = ?");
            parameters.add(regionSlug);
        }
        if (sectionSlug != null && !sectionSlug.isEmpty()) {
            whereConditions.append(" AND c.section_id = (SELECT id FROM section WHERE slug = ?)");
            parameters.add(sectionSlug);
        }
        if (contestGroupSlug != null && !contestGroupSlug.isEmpty()) {
            whereConditions.append(" AND c.contest_group_id = (SELECT id FROM contest_group WHERE slug = ?)");
            parameters.add(contestGroupSlug);
        }
        if (contestSlug != null && !contestSlug.isEmpty()) {
            whereConditions.append(" AND c.slug = ?");
            parameters.add(contestSlug);
        }

        // We need to repeat parameters for each CTE that uses the filters
        List<Object> cteParameters = new ArrayList<>(parameters);

        // Build CTEs
        StringBuilder sql = new StringBuilder();
        sql.append("WITH own_choice_perfs AS (");
        sql.append("SELECT rtp.piece_id, COUNT(*) as cnt ");
        sql.append("FROM contest_result_test_piece rtp ");
        sql.append("INNER JOIN contest_result cr ON cr.id = rtp.contest_result_id ");
        sql.append("INNER JOIN contest_event ce ON ce.id = cr.contest_event_id ");
        sql.append("INNER JOIN contest c ON c.id = ce.contest_id ");
        sql.append("INNER JOIN band b ON b.id = cr.band_id ");
        sql.append("INNER JOIN region reg ON reg.id = b.region_id ");
        sql.append("WHERE 1=1");
        sql.append(whereConditions);
        sql.append(" GROUP BY rtp.piece_id)");

        // Add parameters again for set test CTE
        List<Object> allParameters = new ArrayList<>(cteParameters);

        sql.append(", set_test_perfs AS (");
        sql.append("SELECT etp.piece_id, COUNT(*) as cnt ");
        sql.append("FROM contest_event_test_piece etp ");
        sql.append("INNER JOIN contest_event ce ON ce.id = etp.contest_event_id ");
        sql.append("INNER JOIN contest c ON c.id = ce.contest_id ");
        sql.append("INNER JOIN contest_result cr ON cr.contest_event_id = ce.id ");
        sql.append("INNER JOIN band b ON b.id = cr.band_id ");
        sql.append("INNER JOIN region reg ON reg.id = b.region_id ");
        sql.append("WHERE 1=1");
        sql.append(whereConditions);
        sql.append(" GROUP BY etp.piece_id)");

        allParameters.addAll(parameters);

        // Build main query
        sql.append("SELECT p.name as piece_name, ");
        sql.append("p.slug as piece_slug, ");
        sql.append("p.piece_year as piece_year, ");
        sql.append("comp.surname as composer_surname, ");
        sql.append("comp.first_names as composer_first_names, ");
        sql.append("comp.suffix as composer_suffix, ");
        sql.append("comp.slug as composer_slug, ");
        sql.append("COALESCE(st.cnt, 0) as set_test_count, ");
        sql.append("COALESCE(oc.cnt, 0) as own_choice_count ");
        sql.append("FROM piece p ");
        sql.append("LEFT OUTER JOIN person comp ON comp.id = p.composer_id ");
        sql.append("LEFT OUTER JOIN set_test_perfs st ON st.piece_id = p.id ");
        sql.append("LEFT OUTER JOIN own_choice_perfs oc ON oc.piece_id = p.id ");

        // Filter based on piece type
        if ("SET_TEST".equals(pieceType)) {
            sql.append("WHERE st.cnt > 0 ");
        } else if ("OWN_CHOICE".equals(pieceType)) {
            sql.append("WHERE oc.cnt > 0 ");
        } else {
            sql.append("WHERE COALESCE(st.cnt, 0) > 0 OR COALESCE(oc.cnt, 0) > 0 ");
        }

        sql.append("ORDER BY COALESCE(st.cnt, 0) + COALESCE(oc.cnt, 0) DESC, p.name ASC");

        return SqlExec.execute(entityManager, sql.toString(), allParameters.toArray(), PieceUsageRankingSqlDto.class);
    }
}
