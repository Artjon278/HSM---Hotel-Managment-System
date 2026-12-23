package com.hms.desktop.data;

import com.hms.desktop.model.Dashboard;
import com.hms.desktop.model.VenueType;

/** Source of dashboard data. Swap {@link SampleDashboardService} for an API-backed one later. */
public interface DashboardService {
    Dashboard load(VenueType type);
}
