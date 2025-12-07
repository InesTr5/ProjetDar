package MiniGames;

import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerService {

    private static PlayerService instance;
    private Connection connection;
    private ConcurrentHashMap<String, PlayerSession> onlinePlayers;

    private PlayerService() {
        onlinePlayers = new ConcurrentHashMap<>();
        initDatabase();
    }

    public static synchronized PlayerService getInstance() {
        if (instance == null) {
            instance = new PlayerService();
        }
        return instance;
    }

    private void initDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:players.db");

            String sql = "CREATE TABLE IF NOT EXISTS players (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT UNIQUE NOT NULL," +
                    "password TEXT NOT NULL," +
                    "email TEXT," +
                    "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "last_login DATETIME," +
                    "games_played INTEGER DEFAULT 0," +
                    "games_won INTEGER DEFAULT 0," +
                    "total_score INTEGER DEFAULT 0)";

            Statement stmt = connection.createStatement();
            stmt.execute(sql);

            // Table des parties
            sql = "CREATE TABLE IF NOT EXISTS game_history (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "player1 TEXT NOT NULL," +
                    "player2 TEXT NOT NULL," +
                    "game_type TEXT NOT NULL," +
                    "winner TEXT," +
                    "score INTEGER," +
                    "played_at DATETIME DEFAULT CURRENT_TIMESTAMP)";

            stmt.execute(sql);

            System.out.println("✓ Database initialized successfully");

        } catch (Exception e) {
            System.err.println("❌ Database initialization failed: " + e.getMessage());
        }
    }

    public boolean registerPlayer(String username, String password, String email) {
        try {
            String hashedPassword = hashPassword(password);
            String sql = "INSERT INTO players (username, password, email) VALUES (?, ?, ?)";

            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, username);
            pstmt.setString(2, hashedPassword);
            pstmt.setString(3, email);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Registration error: " + e.getMessage());
            return false;
        }
    }

    public PlayerSession loginPlayer(String username, String password) {
        try {
            String sql = "SELECT * FROM players WHERE username = ? AND password = ?";
            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, username);
            pstmt.setString(2, hashPassword(password));

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // Mettre à jour la dernière connexion
                sql = "UPDATE players SET last_login = CURRENT_TIMESTAMP WHERE username = ?";
                pstmt = connection.prepareStatement(sql);
                pstmt.setString(1, username);
                pstmt.executeUpdate();

                PlayerSession session = new PlayerSession(
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getInt("games_played"),
                        rs.getInt("games_won"),
                        rs.getInt("total_score")
                );

                onlinePlayers.put(username, session);
                return session;
            }

        } catch (SQLException e) {
            System.err.println("Login error: " + e.getMessage());
        }

        return null;
    }

    public void logoutPlayer(String username) {
        onlinePlayers.remove(username);
    }

    public List<PlayerSession> getOnlinePlayers() {
        return new ArrayList<>(onlinePlayers.values());
    }

    public PlayerSession getPlayerStats(String username) {
        try {
            String sql = "SELECT * FROM players WHERE username = ?";
            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, username);

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new PlayerSession(
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getInt("games_played"),
                        rs.getInt("games_won"),
                        rs.getInt("total_score")
                );
            }

        } catch (SQLException e) {
            System.err.println("Get stats error: " + e.getMessage());
        }

        return null;
    }

    public void recordGameResult(String player1, String player2, String gameType, String winner) {
        try {
            String sql = "INSERT INTO game_history (player1, player2, game_type, winner) VALUES (?, ?, ?, ?)";
            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, player1);
            pstmt.setString(2, player2);
            pstmt.setString(3, gameType);
            pstmt.setString(4, winner);
            pstmt.executeUpdate();

            // Mettre à jour les statistiques des joueurs
            updatePlayerStats(player1, player2, winner);

        } catch (SQLException e) {
            System.err.println("Record game error: " + e.getMessage());
        }
    }

    private void updatePlayerStats(String player1, String player2, String winner) {
        try {
            // Incrémenter les parties jouées
            String sql = "UPDATE players SET games_played = games_played + 1 WHERE username IN (?, ?)";
            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, player1);
            pstmt.setString(2, player2);
            pstmt.executeUpdate();

            // Incrémenter les victoires du gagnant
            if (winner != null && !winner.isEmpty()) {
                sql = "UPDATE players SET games_won = games_won + 1, total_score = total_score + 10 WHERE username = ?";
                pstmt = connection.prepareStatement(sql);
                pstmt.setString(1, winner);
                pstmt.executeUpdate();

                // Ajouter 5 points au perdant pour participation
                String loser = winner.equals(player1) ? player2 : player1;
                sql = "UPDATE players SET total_score = total_score + 5 WHERE username = ?";
                pstmt = connection.prepareStatement(sql);
                pstmt.setString(1, loser);
                pstmt.executeUpdate();
            }

        } catch (SQLException e) {
            System.err.println("Update stats error: " + e.getMessage());
        }
    }

    private String hashPassword(String password) {
        // Simple hash pour démonstration - dans un vrai projet utiliser BCrypt
        return Integer.toString(password.hashCode());
    }

    // Classe interne pour les sessions
    public static class PlayerSession {
        public String username;
        public String email;
        public int gamesPlayed;
        public int gamesWon;
        public int totalScore;
        public long loginTime;
        public String currentGame;

        public PlayerSession(String username, String email, int gamesPlayed, int gamesWon, int totalScore) {
            this.username = username;
            this.email = email;
            this.gamesPlayed = gamesPlayed;
            this.gamesWon = gamesWon;
            this.totalScore = totalScore;
            this.loginTime = System.currentTimeMillis();
            this.currentGame = null;
        }

        public double getWinRate() {
            return gamesPlayed > 0 ? (gamesWon * 100.0) / gamesPlayed : 0;
        }

        public String getOnlineDuration() {
            long duration = System.currentTimeMillis() - loginTime;
            long minutes = duration / 60000;
            long seconds = (duration % 60000) / 1000;
            return String.format("%02d:%02d", minutes, seconds);
        }
    }
}