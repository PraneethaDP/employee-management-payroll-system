package ems.util;

/**
 * Small application-wide constants that several classes need.
 * Keeping them here prevents the company name and the slips folder from being
 * duplicated as string literals across the code base.
 */
public final class AppConstants {

    /** Shown in the header of every salary slip and the GUI later. */
    public static final String COMPANY_NAME = "TechnoCore Solutions Pvt. Ltd.";

    /** Folder where exported salary slip text files are written. */
    public static final String SLIPS_DIR = "slips";

    private AppConstants() {
        // Constants only.
    }
}
