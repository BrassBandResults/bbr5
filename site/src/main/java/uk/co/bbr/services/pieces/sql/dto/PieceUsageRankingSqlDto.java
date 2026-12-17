package uk.co.bbr.services.pieces.sql.dto;

import lombok.Getter;
import uk.co.bbr.services.framework.sql.AbstractSqlDto;
import uk.co.bbr.services.people.dao.PersonDao;
import uk.co.bbr.services.pieces.dao.PieceDao;

@Getter
public class PieceUsageRankingSqlDto extends AbstractSqlDto {
    private final String pieceName;
    private final String pieceSlug;
    private final String pieceYear;
    private final String composerSurname;
    private final String composerFirstNames;
    private final String composerSuffix;
    private final String composerSlug;
    private final Integer setTestCount;
    private final Integer ownChoiceCount;

    public PieceUsageRankingSqlDto(Object[] columnList) {
        this.pieceName = this.getString(columnList, 0);
        this.pieceSlug = this.getString(columnList, 1);
        this.pieceYear = this.getString(columnList, 2);
        this.composerSurname = this.getString(columnList, 3);
        this.composerFirstNames = this.getString(columnList, 4);
        this.composerSuffix = this.getString(columnList, 5);
        this.composerSlug = this.getString(columnList, 6);
        this.setTestCount = this.getIntegerOrZero(columnList, 7);
        this.ownChoiceCount = this.getIntegerOrZero(columnList, 8);
    }

    public PieceDao getPiece() {
        PieceDao returnPiece = new PieceDao();
        returnPiece.setName(this.pieceName);
        returnPiece.setSlug(this.pieceSlug);
        returnPiece.setYear(this.pieceYear);

        if (this.composerSlug != null && !this.composerSlug.isEmpty()) {
            PersonDao composer = new PersonDao();
            composer.setSurname(this.composerSurname);
            composer.setFirstNames(this.composerFirstNames);
            composer.setSuffix(this.composerSuffix);
            composer.setSlug(this.composerSlug);
            returnPiece.setComposer(composer);
        }

        return returnPiece;
    }

    public int getTotalCount() {
        int setCount = this.setTestCount != null ? this.setTestCount : 0;
        int ownCount = this.ownChoiceCount != null ? this.ownChoiceCount : 0;
        return setCount + ownCount;
    }
}
