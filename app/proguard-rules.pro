# Room stores these enum names on disk. Keep them stable across optimized upgrades.
-keepclassmembers enum com.bloqade.app.domain.Status { <fields>; }
-keepclassmembers enum com.bloqade.app.domain.Source { <fields>; }
-keepclassmembers enum com.bloqade.app.ui.ticket.Acquisition { <fields>; }
