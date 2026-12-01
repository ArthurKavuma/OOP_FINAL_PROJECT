import service.SaccoBranch;
import web.SaveNestServer;

/**
 * Application entry point for the SaveNest Microfinance &amp; Community Savings System.
 *
 * <p>Initializes an in-memory {@link SaccoBranch} preloaded with realistic Ugandan
 * SACCO data (UGX) and launches the built-in {@link SaveNestServer} on
 * {@code http://localhost:8080}.</p>
 */
public class Main {

    private static final int PORT = 8080;

    /**
     * Launches SaveNest on {@code http://localhost:8080}.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        try {
            SaccoBranch branch = new SaccoBranch("SaveNest Mukono Community SACCO", "SN-MKN-01");
            branch.seedRealisticUgandanData();

            SaveNestServer server = new SaveNestServer(branch, PORT);
            server.start();

            System.out.println("======================================================================");
            System.out.println("  SaveNest Microfinance & Community Savings System (SDG 1: No Poverty)");
            System.out.println("  Branch     : " + branch.getBranchName() + " [" + branch.getBranchCode() + "]");
            System.out.println("  Web Portal : http://localhost:" + PORT);
            System.out.println("  CLI Tests  : java -cp out test.SaveNestIntegrityTest");
            System.out.println("  Press Ctrl+C to stop the server.");
            System.out.println("======================================================================");
        } catch (Exception ex) {
            System.err.println("Failed to start SaveNest server: " + ex.getMessage());
            ex.printStackTrace();
            System.exit(1);
        }
    }
}
