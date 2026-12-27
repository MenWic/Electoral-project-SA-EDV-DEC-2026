package gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core;

import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;

public record GetOccupancySummaryQuery(Long electionId, OccupancyFilter filter) {
}
