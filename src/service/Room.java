package service;

import controller.UserController;
import helper.CountDownTimer;
import helper.CustumDateTimeFormatter;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import model.UserModel;
import run.ServerRun;

public class Room {
    String id;
    String time = "00:00";
    Client client1 = null, client2 = null;
    ArrayList<Client> clients = new ArrayList<>();

    boolean gameStarted = false;
    CountDownTimer matchTimer;
    CountDownTimer waitingTimer;

    String resultClient1;
    String resultClient2;

    String playAgainC1;
    String playAgainC2;
    String waitingTime = "00:00";

    String resultRes;
    String resultData;
    boolean isGameSaved = false;

    boolean checkSubmit = false;

    boolean checkAgain = false;

    public LocalDateTime startedTime;

    // Đếm số ván đã chơi trong trận (ván đầu = 1)
    private int currentRound = 0;
    private static final int MAX_ROUNDS = 5; // Giới hạn tối đa 5 ván mỗi trận

    // Điểm số tổng cho cả trận
    private int scoreClient1 = 0; // Số ván thắng của client1
    private int scoreClient2 = 0; // Số ván thắng của client2

    public Room(String id) {
        // room id
        this.id = id;
        this.currentRound = 0;
        this.scoreClient1 = 0;
        this.scoreClient2 = 0;
    }

    public boolean isGameStarted() {
        return gameStarted;
    }

    public void startGame() {
        gameStarted = true;
        currentRound++; // Tăng số ván khi bắt đầu game

        matchTimer = new CountDownTimer(61); // 60 seconds + 1 buffer
        matchTimer.setTimerCallBack(
                null,
                (Callable) () -> {
                    time = "" + CustumDateTimeFormatter.secondsToMinutes(matchTimer.getCurrentTick());
                    System.out.println(time);
                    if (time.equals("00:00")) {
                        if (!checkSubmit) {
                            waitingClientTimer();
                            checkSubmit = false;
                        }
                        if (resultClient1 == null && resultClient2 == null) {
                            draw();
                            broadcast("RESULT_GAME;success;DRAW;" + client1.getLoginUser() + ";"
                                    + client2.getLoginUser() + ";" + id);
                        }
                    }
                    return null;
                },
                1);
    }

    public void waitingClientTimer() {
        waitingTimer = new CountDownTimer(61); // 60 seconds + 1 buffer
        waitingTimer.setTimerCallBack(
                null,
                (Callable) () -> {
                    waitingTime = "" + CustumDateTimeFormatter.secondsToMinutes(waitingTimer.getCurrentTick());
                    System.out.println("waiting: " + waitingTime);
                    if (waitingTime.equals("00:00")) {
                        if (playAgainC1 == null && playAgainC2 == null) {
                            broadcast("ASK_PLAY_AGAIN;NO");
                            deleteRoom();
                        }
                    }
                    return null;
                },
                1);
    }

    public void deleteRoom() {
        // client1.setJoinedRoom(null);
        // client1.setcCompetitor(null);
        // client2.setJoinedRoom(null);
        // client2.setcCompetitor(null);
        // Dừng timer trước khi xóa
        if (matchTimer != null) {
            matchTimer.stopTimer();
            matchTimer = null;
        }
        if (waitingTimer != null) {
            waitingTimer.stopTimer();
            waitingTimer = null;
        }

        // Ngắt liên kết client với phòng
        if (client1 != null) {
            client1.setJoinedRoom(null);
            client1.setcCompetitor(null);
        }
        if (client2 != null) {
            client2.setJoinedRoom(null);
            client2.setcCompetitor(null);
        }

        ServerRun.roomManager.safeRemove(this);
    }

    public void resetRoom() {
        // Dừng timer cũ nếu còn hoạt động
        if (matchTimer != null) {
            matchTimer.stopTimer();
            matchTimer = null;
        }
        if (waitingTimer != null) {
            waitingTimer.stopTimer();
            waitingTimer = null;
        }

        gameStarted = false;
        resultClient1 = null;
        resultClient2 = null;
        playAgainC1 = null;
        playAgainC2 = null;
        resultData = null;
        resultRes = null;
        time = "00:00";
        waitingTime = "00:00";
        checkSubmit = false;
        checkAgain = false;
        isGameSaved = false;
        // KHÔNG reset currentRound, scoreClient1, scoreClient2 ở đây - chỉ reset khi
        // kết thúc trận
    }

    public String handleResultClient() throws SQLException {
        int timeClient1 = 0;
        int timeClient2 = 0;

        if (resultClient1 != null) {
            String[] splitted1 = resultClient1.split(";");
            timeClient1 = Integer.parseInt(splitted1[6]);
        }
        if (resultClient2 != null) {
            String[] splitted2 = resultClient2.split(";");
            timeClient2 = Integer.parseInt(splitted2[6]);
        }

        if (resultClient1 == null & resultClient2 == null) {
            draw();
            return "DRAW";
        } else if (resultClient1 != null && resultClient2 == null) {
            if (calculateResult(resultClient1) > 0) {
                client1Win(timeClient1);
                return client1.getLoginUser();
            } else {
                draw();
                return "DRAW";
            }
        } else if (resultClient1 == null && resultClient2 != null) {
            if (calculateResult(resultClient2) > 0) {
                client2Win(timeClient2);
                return client2.getLoginUser();
            } else {
                draw();
                return "DRAW";
            }
        } else if (resultClient1 != null && resultClient2 != null) {
            int pointClient1 = calculateResult(resultClient1);
            int pointClient2 = calculateResult(resultClient2);

            if (pointClient1 > pointClient2) {
                client1Win(timeClient1);
                return client1.getLoginUser();
            } else if (pointClient1 < pointClient2) {
                client2Win(timeClient2);
                return client2.getLoginUser();
            } else {
                draw();
                return "DRAW";
            }
        }
        return null;
    }

    public int calculateResult(String received) {
        String[] splitted = received.split(";");

        String user1 = splitted[1];

        int i = 0;

        int answer = Integer.parseInt(splitted[4]);
        String imagePath = splitted[5];
        this.resultRes = Integer.toString(new Result().getResult(imagePath));
        if (answer == new Result().getResult(imagePath)) {
            i++;
        }

        System.out.println(user1 + " : " + i + " cau dung");
        return i;
    }

    public void draw() throws SQLException {
        UserModel user1 = new UserController().getUser(client1.getLoginUser());
        UserModel user2 = new UserController().getUser(client2.getLoginUser());

        user1.setDraw(user1.getDraw() + 1);
        user2.setDraw(user2.getDraw() + 1);

        user1.setScore(user1.getScore() + 0.5f);
        user2.setScore(user2.getScore() + 0.5f);

        int totalMatchUser1 = user1.getWin() + user1.getDraw() + user1.getLose();
        int totalMatchUser2 = user2.getWin() + user2.getDraw() + user2.getLose();

        float newAvgCompetitor1 = (totalMatchUser1 * user1.getAvgCompetitor() + user2.getScore())
                / (totalMatchUser1 + 1);
        float newAvgCompetitor2 = (totalMatchUser2 * user1.getAvgCompetitor() + user1.getScore())
                / (totalMatchUser2 + 1);

        // newAvgCompetitor1 = Math.round(newAvgCompetitor1 * 100) / 100;
        // newAvgCompetitor2 = Math.round(newAvgCompetitor2 * 100) / 100;

        user1.setAvgCompetitor(newAvgCompetitor1);
        user2.setAvgCompetitor(newAvgCompetitor2);

        new UserController().updateUser(user1);
        new UserController().updateUser(user2);
    }

    public void client1Win(int time) throws SQLException {
        UserModel user1 = new UserController().getUser(client1.getLoginUser());
        UserModel user2 = new UserController().getUser(client2.getLoginUser());

        user1.setWin(user1.getWin() + 1);
        user2.setLose(user2.getLose() + 1);

        user1.setScore(user1.getScore() + 1);

        // Tăng điểm tổng cho trận
        scoreClient1++;

        int totalMatchUser1 = user1.getWin() + user1.getDraw() + user1.getLose();
        int totalMatchUser2 = user2.getWin() + user2.getDraw() + user2.getLose();

        float newAvgCompetitor1 = (totalMatchUser1 * user1.getAvgCompetitor() + user2.getScore())
                / (totalMatchUser1 + 1);
        float newAvgCompetitor2 = (totalMatchUser2 * user1.getAvgCompetitor() + user1.getScore())
                / (totalMatchUser2 + 1);

        user1.setAvgCompetitor(newAvgCompetitor1);
        user2.setAvgCompetitor(newAvgCompetitor2);

        float newAvgTime1 = (totalMatchUser1 * user1.getAvgTime() + time) / (totalMatchUser1 + 1);
        System.out.println("newAvgTime1: " + newAvgTime1);
        user1.setAvgTime(newAvgTime1);

        new UserController().updateUser(user1);
        new UserController().updateUser(user2);
    }

    public void client2Win(int time) throws SQLException {
        UserModel user1 = new UserController().getUser(client1.getLoginUser());
        UserModel user2 = new UserController().getUser(client2.getLoginUser());

        user2.setWin(user2.getWin() + 1);
        user1.setLose(user1.getLose() + 1);

        user2.setScore(user2.getScore() + 1);

        // Tăng điểm tổng cho trận
        scoreClient2++;

        int totalMatchUser1 = user1.getWin() + user1.getDraw() + user1.getLose();
        int totalMatchUser2 = user2.getWin() + user2.getDraw() + user2.getLose();

        float newAvgCompetitor1 = (totalMatchUser1 * user1.getAvgCompetitor() + user2.getScore())
                / (totalMatchUser1 + 1);
        float newAvgCompetitor2 = (totalMatchUser2 * user2.getAvgCompetitor() + user1.getScore())
                / (totalMatchUser2 + 1);

        user1.setAvgCompetitor(newAvgCompetitor1);
        user2.setAvgCompetitor(newAvgCompetitor2);

        float newAvgTime2 = (totalMatchUser2 * user2.getAvgTime() + time) / (totalMatchUser2 + 1);
        System.out.println("newAvgTime2: " + newAvgTime2);
        user2.setAvgTime(newAvgTime2);

        new UserController().updateUser(user1);
        new UserController().updateUser(user2);
    }

    public void userLeaveGame(String username) throws SQLException {
        if (client1.getLoginUser().equals(username)) {
            client2Win(0);
        } else if (client2.getLoginUser().equals(username)) {
            client1Win(0);
        }
    }

    // public String handlePlayAgain () {
    // if (playAgainC1 == null || playAgainC2 == null) {
    // return "NO";
    // } else if (playAgainC1.equals("YES") && playAgainC2.equals("YES")) {
    // return "YES";
    // } else if (playAgainC1.equals("NO") && playAgainC2.equals("YES")) {
    //// ServerRun.clientManager.sendToAClient(client2.getLoginUser(),
    // "ASK_PLAY_AGAIN;NO");
    //// deleteRoom();
    // return "NO";
    // } else if (playAgainC2.equals("NO") && playAgainC2.equals("YES")) {
    //// ServerRun.clientManager.sendToAClient(client1.getLoginUser(),
    // "ASK_PLAY_AGAIN;NO");
    //// deleteRoom();
    // return "NO";
    // } else {
    // return "NO";
    // }
    // }
    public String handlePlayAgain() {
        // Nếu một trong hai người chưa phản hồi thì chưa làm gì
        if (playAgainC1 == null || playAgainC2 == null) {
            return "WAIT";
        }

        // Kiểm tra nếu đã đạt giới hạn 5 ván
        if (currentRound >= MAX_ROUNDS) {
            System.out.println("✓ Đã chơi đủ 5 ván, tự động kết thúc trận.");

            // Gửi kết quả tổng cho cả hai client
            String finalResult = "MATCH_FINISHED;" + currentRound + ";" +
                    client1.getLoginUser() + ";" + scoreClient1 + ";" +
                    client2.getLoginUser() + ";" + scoreClient2;
            ServerRun.clientManager.sendToAClient(client1.getLoginUser(), finalResult);
            ServerRun.clientManager.sendToAClient(client2.getLoginUser(), finalResult);

            // Dừng toàn bộ timer
            if (matchTimer != null)
                matchTimer.stopTimer();
            if (waitingTimer != null)
                waitingTimer.stopTimer();

            // Xóa phòng sau khi kết thúc
            deleteRoom();
            return "NO";
        }

        // Cả hai cùng muốn chơi tiếp và chưa đạt giới hạn
        if (playAgainC1.equals("YES") && playAgainC2.equals("YES")) {
            System.out.println("➡ Cả hai chọn chơi tiếp, bắt đầu ván " + (currentRound + 1) + "/" + MAX_ROUNDS + "...");

            // Chỉ reset dữ liệu ván, không xóa phòng
            resetRoom();
            // Có thể gửi tín hiệu "bắt đầu ván mới" tới client (không tạo lại phòng)
            ServerRun.clientManager.sendToAClient(client1.getLoginUser(), "NEW_ROUND");
            ServerRun.clientManager.sendToAClient(client2.getLoginUser(), "NEW_ROUND");

            // Bắt đầu lại phần logic câu hỏi hoặc timer của ván mới
            nextRound();

            return "YES";
        }

        // Nếu một trong hai chọn “NO”
        if (playAgainC1.equals("NO") || playAgainC2.equals("NO")) {
            System.out.println("❌ Một người từ chối chơi tiếp → kết thúc trận.");

            // Gửi thông báo kết thúc cho cả hai
            ServerRun.clientManager.sendToAClient(client1.getLoginUser(), "END_MATCH");
            ServerRun.clientManager.sendToAClient(client2.getLoginUser(), "END_MATCH");

            // Dừng toàn bộ timer nếu có
            if (matchTimer != null)
                matchTimer.stopTimer();
            if (waitingTimer != null)
                waitingTimer.stopTimer();

            // Xóa phòng sau khi kết thúc hẳn
            deleteRoom();
            // resetRoom();
            return "NO";
        }

        return "WAIT";
    }

    public void nextRound() {
        // Tăng số ván khi bắt đầu ván mới
        currentRound++;

        // Tạo câu hỏi mới giống như logic trong onReceiveStartGame
        // Sử dụng danh sách key thực tế từ Question để đảm bảo luôn có đáp án
        Question randomQuestion = Question.getRandomQuestion();
        String imagePath = randomQuestion.getImagePath();
        String question = randomQuestion.getQuestionText();

        // Lấy số từ đường dẫn ảnh (image1.jpg -> 1)
        int randomNumber = 1;
        try {
            String filename = imagePath.substring(imagePath.lastIndexOf("image") + 5);
            filename = filename.substring(0, filename.lastIndexOf("."));
            randomNumber = Integer.parseInt(filename);
        } catch (Exception e) {
            System.err.println("Error parsing image number from path: " + imagePath);
            randomNumber = 1;
        }

        // ImagePath và question đã được lấy từ getRandomQuestion() ở trên

        // Định dạng message giống hệt START_GAME để client xử lý đúng
        // Format:
        // "START_GAME;success;roomId;randomNumber;question;imagePath;currentRound;MAX_ROUNDS;client1Username;client2Username;scoreClient1;scoreClient2;client1Score;client2Score"
        // Thêm thông tin số ván hiện tại, username, số ván thắng và điểm Score từ
        // database
        float client1Score = 0;
        float client2Score = 0;
        try {
            UserModel u1 = new UserController().getUser(client1.getLoginUser());
            UserModel u2 = new UserController().getUser(client2.getLoginUser());
            if (u1 != null)
                client1Score = u1.getScore();
            if (u2 != null)
                client2Score = u2.getScore();
        } catch (Exception e) {
            System.err.println("Error getting user scores: " + e.getMessage());
        }

        String data = "START_GAME;success;" + id + ";" + randomNumber + ";" + question + ";" + imagePath + ";"
                + currentRound + ";" + MAX_ROUNDS + ";" + client1.getLoginUser() + ";" + client2.getLoginUser() + ";"
                + scoreClient1 + ";" + scoreClient2 + ";" + client1Score + ";" + client2Score;

        // Gửi thông tin ván mới tới cả hai client
        broadcast(data);

        // Đánh dấu game đã bắt đầu và khởi động timer
        gameStarted = true;

        matchTimer = new CountDownTimer(61); // 60 seconds + 1 buffer
        matchTimer.setTimerCallBack(
                null,
                (Callable) () -> {
                    time = "" + CustumDateTimeFormatter.secondsToMinutes(matchTimer.getCurrentTick());
                    System.out.println(time);
                    if (time.equals("00:00")) {
                        if (!checkSubmit) {
                            waitingClientTimer();
                            checkSubmit = false;
                        }
                        if (resultClient1 == null && resultClient2 == null) {
                            try {
                                draw();
                                broadcast("RESULT_GAME;success;DRAW;" + client1.getLoginUser() + ";"
                                        + client2.getLoginUser() + ";" + id);
                            } catch (SQLException ex) {
                                System.err.println("Error in draw: " + ex.getMessage());
                            }
                        }
                    }
                    return null;
                },
                1);
    }

    // add/remove client
    public boolean addClient(Client c) {
        if (!clients.contains(c)) {
            clients.add(c);
            if (client1 == null) {
                client1 = c;
            } else if (client2 == null) {
                client2 = c;
            }
            return true;
        }
        return false;
    }

    public boolean removeClient(Client c) {
        if (clients.contains(c)) {
            clients.remove(c);
            return true;
        }
        return false;
    }

    // broadcast messages
    public void broadcast(String msg) {
        clients.forEach((c) -> {
            c.sendData(msg);
        });
    }

    public Client find(String username) {
        for (Client c : clients) {
            if (c.getLoginUser() != null && c.getLoginUser().equals(username)) {
                return c;
            }
        }
        return null;
    }

    // gets sets
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Client getClient1() {
        return client1;
    }

    public void setClient1(Client client1) {
        this.client1 = client1;
    }

    public Client getClient2() {
        return client2;
    }

    public void setClient2(Client client2) {
        this.client2 = client2;
    }

    public ArrayList<Client> getClients() {
        return clients;
    }

    public void setClients(ArrayList<Client> clients) {
        this.clients = clients;
    }

    public int getSizeClient() {
        return clients.size();
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getResultClient1() {
        return resultClient1;
    }

    public void setResultClient1(String resultClient1) {
        this.resultClient1 = resultClient1;
    }

    public String getResultClient2() {
        return resultClient2;
    }

    public void setResultClient2(String resultClient2) {
        this.resultClient2 = resultClient2;
    }

    public String getPlayAgainC1() {
        return playAgainC1;
    }

    public void setPlayAgainC1(String playAgainC1) {
        this.playAgainC1 = playAgainC1;
    }

    public String getPlayAgainC2() {
        return playAgainC2;
    }

    public void setPlayAgainC2(String playAgainC2) {
        this.playAgainC2 = playAgainC2;
    }

    public String getWaitingTime() {
        return waitingTime;
    }

    public void setWaitingTime(String waitingTime) {
        this.waitingTime = waitingTime;
    }

    public void setGameSaved(boolean e) {
        this.isGameSaved = e;
    }

    public boolean getGameSaved() {
        return this.isGameSaved;
    }

    public void resetMarchTime() {
        this.time = "00:00";
    }

    public void resetWaitingTime() {
        this.waitingTime = "00:00";
    }

    public void setCheckSubmit(boolean check) {
        this.checkSubmit = check;
    }

    public void setCheckAgain(boolean check) {
        this.checkAgain = check;
    }

    public boolean getCheckAgain() {
        return this.checkAgain;
    }

    public void stopWaiting() {
        this.waitingTimer.stopTimer();
    }

    public String getResultRes() {
        return this.resultRes;
    }

    public String getResultData() {
        return resultData;
    }

    public void setResultData(String resultData) {
        this.resultData = resultData;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getMaxRounds() {
        return MAX_ROUNDS;
    }

    public int getScoreClient1() {
        return scoreClient1;
    }

    public int getScoreClient2() {
        return scoreClient2;
    }

}
