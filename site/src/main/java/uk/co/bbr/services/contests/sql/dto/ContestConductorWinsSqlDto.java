package uk.co.bbr.services.contests.sql.dto;

import lombok.Getter;
import uk.co.bbr.services.framework.sql.AbstractSqlDto;

@Getter
public class ContestConductorWinsSqlDto extends AbstractSqlDto {
    private final String conductorSlug;
    private final String conductorName;
    private final int winCount;

    public ContestConductorWinsSqlDto(Object[] columnList) {
        this.conductorSlug = this.getString(columnList, 0);
        this.conductorName = this.getString(columnList, 1);
        this.winCount = this.getInteger(columnList,2);
    }
}
