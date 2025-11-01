/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package service;

import controller.GameController;
import controller.UserController;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import run.ServerRun;
//import helper.Question;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import model.Game;
import model.UserModel;

/**
 *
 * @author admin
 */
public class Client implements Runnable {
    Socket s;
    DataInputStream dis;
    DataOutputStream dos;

    String loginUser;
    Client cCompetitor;
    
//    ArrayList<Client> clients
    Room joinedRoom; // if == null => chua vao phong nao het

    public Client(Socket s) throws IOException {
        this.s = s;

        // obtaining input and output streams 
        this.dis = new DataInputStream(s.getInputStream());
        this.dos = new DataOutputStream(s.getOutputStream());
    }

    @Override
    public void run() {

        String received;
        boolean running = true;

        while (!ServerRun.isShutDown) {
            try {
                // receive the request from client
                received = dis.readUTF();

                System.out.println(received);
                String type = received.split(";")[0];
               
                switch (type) {
                    case "LOGIN":
                        onReceiveLogin(received);
                        break;
                    case "REGISTER":
                        onReceiveRegister(received);
                        break;
                    case "GET_LIST_ONLINE":
                        onReceiveGetListOnline();
                        break;
                    case "GET_INFO_USER":
                        onReceiveGetInfoUser(received);
                        break;
                    case "LOGOUT":
                        onReceiveLogout();
                        break;  
                    case "CLOSE":
                        onReceiveClose();
                        break; 
                    // chat
                    case "INVITE_TO_CHAT":
                        onReceiveInviteToChat(received);
                        break;
                    case "ACCEPT_MESSAGE":
                        onReceiveAcceptMessage(received);
                        break;
                    case "NOT_ACCEPT_MESSAGE":
                        onReceiveNotAcceptMessage(received);
                        break;
                    case "LEAVE_TO_CHAT":
                        onReceiveLeaveChat(received);
                        break;
                    case "CHAT_MESSAGE":
                        onReceiveChatMessage(received);
                        break;
                    case "CHATALL":
                        onReceiveChatAll(received);
                        break;
                    case "CHAT":
                        onReceiveChat(received);
                        break;
                    case "RANKING":
                        onReceiveRanking();
                        break;
                    case "LOADUSER":
                        onReceiveUser(received);
                        break;
                    // play
                    case "INVITE_TO_PLAY":
                        onReceiveInviteToPlay(received);
                        break;
                    case "ACCEPT_PLAY":
                        onReceiveAcceptPlay(received);
                        break;
                    case "NOT_ACCEPT_PLAY":
                        onReceiveNotAcceptPlay(received);
                        break;
                    case "LEAVE_TO_GAME":
                        onReceiveLeaveGame(received);
                        break;
                    case "CHECK_STATUS_USER":
                        onReceiveCheckStatusUser(received);
                        break;
                    case "START_GAME":
                        onReceiveStartGame(received);
                        break;
                    case "SUBMIT_RESULT":
                        onReceiveSubmitResult(received);
                        break;
                    case "ASK_PLAY_AGAIN":
                        onReceiveAskPlayAgain(received);
                        break;
                        
                    case "EXIT":
                        running = false;
                }

            } catch (IOException ex) {

                // leave room if needed
//                onReceiveLeaveRoom("");
                break;
            } catch (SQLException ex) {
                Logger.getLogger(Client.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        try {
            // closing resources 
            this.s.close();
            this.dis.close();
            this.dos.close();
            System.out.println("- Client disconnected: " + s);

            // remove from clientManager
            ServerRun.clientManager.remove(this);

        } catch (IOException ex) {
            Logger.getLogger(Client.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    // send data fucntions
    public String sendData(String data) {
        try {
            this.dos.writeUTF(data);
            return "success";
        } catch (IOException e) {
            System.err.println("Send data failed!");
            return "failed;" + e.getMessage();
        }
    }
    
    private void onReceiveLogin(String received) {
        // get email / password from data
        String[] splitted = received.split(";");
        String username = splitted[1];
        String password = splitted[2];

        // check login
        String result = new UserController().login(username, password);

        if (result.split(";")[0].equals("success")) {
            // set login user
            this.loginUser = username;
        }
        
        // send result
        sendData("LOGIN" + ";" + result);
        String msg = "CHAT;[Server]: " + username + " is online\n";
        ServerRun.clientManager.broadcast(msg);
        onReceiveGetListOnline();
    }
    
    private void onReceiveRegister(String received) {
        // get email / password from data
        String[] splitted = received.split(";");
        String username = splitted[1];
        String password = splitted[2];

        // reigster
        String result = new UserController().register(username, password);

        // send result
        sendData("REGISTER" + ";" + result);
    }
    
    private void onReceiveGetListOnline() {
        String result = ServerRun.clientManager.getListUseOnline();
        
        // send result
        String msg = "GET_LIST_ONLINE" + ";" + result;
        ServerRun.clientManager.broadcast(msg);
    }
    
    private void onReceiveGetInfoUser(String received) {
        String[] splitted = received.split(";");
        String username = splitted[1];
        // get info user
        String result = new UserController().getInfoUser(username);
        
        String status = "";
        Client c = ServerRun.clientManager.find(username);
        if (c == null) {
            status = "Offline";
        } else {
            if (c.getJoinedRoom() == null) {
                status = "Online";
            } else {
                status = "In Game";
            }
        }
                
        // send result
        sendData("GET_INFO_USER" + ";" + result + ";" + status);
    }
    
    private void onReceiveRanking(){
        String res = new UserController().getRanking();
        sendData("RANKING" + ";" + res);
    }
    
    public void onReceiveUser(String received){
        String[] splitted = received.split(";");
        String username = splitted[1];
        String password = splitted[2];
        String res = new UserController().login(username, password);
        sendData("LOADUSER" + ";" + res );
    }
    
    public void onReceiveChatAll(String received){
        sendData(received);
    }
    
    public void onReceiveChat(String received){
//        sendData(received);
        ServerRun.clientManager.broadcast(received);
    }
    
    private void onReceiveLogout() {
        String username = this.loginUser;
        this.loginUser = null;
        // send result
        sendData("LOGOUT" + ";" + "success");
        String msg = "CHAT;[Server]: " + username + " is offline\n";
        ServerRun.clientManager.broadcast(msg);
        onReceiveGetListOnline();
    }
    
    private void onReceiveInviteToChat(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        
        // send result
        String msg = "INVITE_TO_CHAT;" + "success;" + userHost + ";" + userInvited;
        ServerRun.clientManager.sendToAClient(userInvited, msg);
    }
    
    private void onReceiveAcceptMessage(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        
        // send result
        String msg = "ACCEPT_MESSAGE;" + "success;" + userHost + ";" + userInvited;
        ServerRun.clientManager.sendToAClient(userHost, msg);
    }      
      
    private void onReceiveNotAcceptMessage(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        
        // send result
        String msg = "NOT_ACCEPT_MESSAGE;" + "success;" + userHost + ";" + userInvited;
        ServerRun.clientManager.sendToAClient(userHost, msg);
    }      
    
    private void onReceiveLeaveChat(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        
        // send result
        String msg = "LEAVE_TO_CHAT;" + "success;" + userHost + ";" + userInvited;
        ServerRun.clientManager.sendToAClient(userInvited, msg);
    }      
    
    private void onReceiveChatMessage(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        String message = splitted[3];
        
        // send result
        String msg = "CHAT_MESSAGE;" + "success;" + userHost + ";" + userInvited + ";" + message;
        ServerRun.clientManager.sendToAClient(userInvited, msg);
    }    
    
    private void onReceiveInviteToPlay(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        
        // create new room
        joinedRoom = ServerRun.roomManager.createRoom();
        // add client
        Client c = ServerRun.clientManager.find(loginUser);
        joinedRoom.addClient(this);
        cCompetitor = ServerRun.clientManager.find(userInvited);
        
        // send result
        String msg = "INVITE_TO_PLAY;" + "success;" + userHost + ";" + userInvited + ";" + joinedRoom.getId();
        ServerRun.clientManager.sendToAClient(userInvited, msg);
    }
    
    private void onReceiveAcceptPlay(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        String roomId = splitted[3];
        
        Room room = ServerRun.roomManager.find(roomId);
        joinedRoom = room;
        joinedRoom.addClient(this);
        
        cCompetitor = ServerRun.clientManager.find(userHost);
        
        // send result
        String msg = "ACCEPT_PLAY;" + "success;" + userHost + ";" + userInvited + ";" + joinedRoom.getId();
        ServerRun.clientManager.sendToAClient(userHost, msg);
        
    }      
      
    private void onReceiveNotAcceptPlay(String received) {
        String[] splitted = received.split(";");
        String userHost = splitted[1];
        String userInvited = splitted[2];
        String roomId = splitted[3];
        
        // userHost out room
        ServerRun.clientManager.find(userHost).setJoinedRoom(null);
        // Delete competitor of userhost
        ServerRun.clientManager.find(userHost).setcCompetitor(null);
        
        // delete room
        Room room = ServerRun.roomManager.find(roomId);
        ServerRun.roomManager.remove(room);
        
        // send result
        String msg = "NOT_ACCEPT_PLAY;" + "success;" + userHost + ";" + userInvited + ";" + room.getId();
        ServerRun.clientManager.sendToAClient(userHost, msg);
    }      
    
    private void onReceiveLeaveGame(String received) throws SQLException {
        String[] splitted = received.split(";");
        String user1 = splitted[1];
        String user2 = splitted[2];
        String roomId = splitted[3];
        
        joinedRoom.userLeaveGame(user1);
        
        this.cCompetitor = null;
        this.joinedRoom = null;
        
        // delete room
        Room room = ServerRun.roomManager.find(roomId);
        ServerRun.roomManager.remove(room);
        
        // userHost out room
        Client c = ServerRun.clientManager.find(user2);
        c.setJoinedRoom(null);
        // Delete competitor of userhost
        c.setcCompetitor(null);
        
        // send result
        String msg = "LEAVE_TO_GAME;" + "success;" + user1 + ";" + user2;
        ServerRun.clientManager.sendToAClient(user2, msg);
    }      
    
    private void onReceiveCheckStatusUser(String received) {
        String[] splitted = received.split(";");
        String username = splitted[1];
        
        String status = "";
        Client c = ServerRun.clientManager.find(username);
        if (c == null) {
            status = "OFFLINE";
        } else {
            if (c.getJoinedRoom() == null) {
                status = "ONLINE";
            } else {
                status = "INGAME";
            }
        }
        // send result
        sendData("CHECK_STATUS_USER" + ";" + username + ";" + status);
    }
            
    private void onReceiveStartGame(String received) {
        String[] splitted = received.split(";");
        String user1 = splitted[1];
        String user2 = splitted[2];
        String roomId = splitted[3];
        
        // Sử dụng getRandomQuestion() để đảm bảo luôn chọn ảnh có trong danh sách
        Question randomQuestionObj = Question.getRandomQuestion();
        String imagePath = randomQuestionObj.getImagePath();
        String question = randomQuestionObj.getQuestionText();
        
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
        
        // Định dạng message nhất quán với nextRound() - thêm currentRound, MAX_ROUNDS, username, số ván thắng và điểm Score
        // Format: "START_GAME;success;roomId;randomNumber;question;imagePath;currentRound;MAX_ROUNDS;client1Username;client2Username;scoreClient1;scoreClient2;client1Score;client2Score"
        // Lưu ý: currentRound sẽ được tăng trong startGame(), nên ở đây dùng getCurrentRound() + 1
        int currentRound = joinedRoom.getCurrentRound() + 1; // Ván đầu tiên = 1 (vì currentRound bắt đầu từ 0)
        int maxRounds = joinedRoom.getMaxRounds();
        int scoreClient1 = joinedRoom.getScoreClient1();
        int scoreClient2 = joinedRoom.getScoreClient2();
        String client1Username = joinedRoom.getClient1().getLoginUser();
        String client2Username = joinedRoom.getClient2().getLoginUser();
        
        // Lấy điểm Score từ database
        float client1Score = 0;
        float client2Score = 0;
        try {
            UserModel u1 = new UserController().getUser(client1Username);
            UserModel u2 = new UserController().getUser(client2Username);
            if (u1 != null) client1Score = u1.getScore();
            if (u2 != null) client2Score = u2.getScore();
        } catch (Exception e) {
            System.err.println("Error getting user scores: " + e.getMessage());
        }
        
        String data = "START_GAME;success;" + roomId + ";" + randomNumber + ";" + question + ";" + imagePath + ";" + currentRound + ";" + maxRounds + ";" + client1Username + ";" + client2Username + ";" + scoreClient1 + ";" + scoreClient2 + ";" + client1Score + ";" + client2Score;
        
        // Send question here
        joinedRoom.resetRoom();
        joinedRoom.broadcast(data);
        joinedRoom.startGame(); // startGame() sẽ tăng currentRound lên (0 -> 1 cho ván đầu)
    } 
    
    private void onReceiveSubmitResult(String received) throws SQLException {
        String[] splitted = received.split(";");
        String user1 = splitted[1];
        String user2 = splitted[2];
        String roomId = splitted[3];
        String questId = splitted[splitted.length - 1];
        if (user1.equals(joinedRoom.getClient1().getLoginUser())) {
            joinedRoom.setResultClient1(received);
        } else if (user1.equals(joinedRoom.getClient2().getLoginUser())) {
            joinedRoom.setResultClient2(received);
        }
        
        while (!joinedRoom.getTime().equals("00:00") && joinedRoom.getTime() != null && (joinedRoom.getResultClient1() == null || joinedRoom.getResultClient2() == null)) {
            System.out.println(joinedRoom.getTime());
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ex) {
                Logger.getLogger(Client.class.getName()).log(Level.SEVERE, null, ex);
            }
        } 
        joinedRoom.resetMarchTime();
        joinedRoom.waitingClientTimer();
        joinedRoom.setCheckSubmit(true);
        String result = "";
       
        synchronized (joinedRoom) {
        
            if(!joinedRoom.getGameSaved()){
                result = joinedRoom.handleResultClient();
                joinedRoom.setResultData(result);
                String player1 = joinedRoom.getClient1().getLoginUser();
                String player2 = joinedRoom.getClient2().getLoginUser();
                LocalDateTime currentDateTime = LocalDateTime.now();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                String date = currentDateTime.format(formatter);
                String note = "";
                if(result.equals("DRAW")){
                    note = "draw";
                } else if(result.equals(player1)){
                    note = player1 + " gianh chien thang";
                } else note = player2 + " gianh chien thang";

                joinedRoom.setGameSaved(true);
                Game game = new Game(player1, player2, Integer.parseInt(questId), result, date, note);
                System.out.println(game);
                new GameController().saveGame(game);
            } else {
                joinedRoom.setGameSaved(false);
            }
        } 
        // Thêm điểm số (số ván thắng và Score từ database) vào message kết quả
        String client1Username = joinedRoom.getClient1().getLoginUser();
        String client2Username = joinedRoom.getClient2().getLoginUser();
        
        // Lấy điểm Score từ database (đã được cập nhật sau khi tính kết quả)
        float client1Score = 0;
        float client2Score = 0;
        try {
            UserModel u1 = new UserController().getUser(client1Username);
            UserModel u2 = new UserController().getUser(client2Username);
            if (u1 != null) client1Score = u1.getScore();
            if (u2 != null) client2Score = u2.getScore();
        } catch (Exception e) {
            System.err.println("Error getting user scores: " + e.getMessage());
        }
        
        String data = "RESULT_GAME;success;" + joinedRoom.getResultData()
                + ";" + client1Username + ";" + client2Username + ";" + joinedRoom.getId() + ";" + joinedRoom.getResultRes() 
                + ";" + joinedRoom.getScoreClient1() + ";" + joinedRoom.getScoreClient2() + ";" + client1Score + ";" + client2Score;
        System.out.println(data);
        joinedRoom.broadcast(data);
    } 
    
    private void onReceiveAskPlayAgain(String received) throws SQLException {
        String[] splitted = received.split(";");
        String reply = splitted[1];
        String user1 = splitted[2];
        
        System.out.println("client1: " + joinedRoom.getClient1().getLoginUser());
        System.out.println("client2: " + joinedRoom.getClient2().getLoginUser());
        
        if(reply.equals("NO")){
            joinedRoom.resetWaitingTime();
        }
        
        if (user1.equals(joinedRoom.getClient1().getLoginUser())) {
            joinedRoom.setPlayAgainC1(reply);
        } else if (user1.equals(joinedRoom.getClient2().getLoginUser())) {
            joinedRoom.setPlayAgainC2(reply);
        }
        
        // Nếu một người đã chọn NO, không cần chờ nữa - xử lý ngay
        if (reply.equals("NO") || 
            (joinedRoom.getPlayAgainC1() != null && joinedRoom.getPlayAgainC1().equals("NO")) ||
            (joinedRoom.getPlayAgainC2() != null && joinedRoom.getPlayAgainC2().equals("NO"))) {
            // Không cần chờ, xử lý ngay
        } else {
            // Chỉ chờ nếu cả hai đều chưa chọn NO
            boolean checkAgain = joinedRoom.getPlayAgainC1() == null || joinedRoom.getPlayAgainC2() == null;
            
            while (!joinedRoom.getWaitingTime().equals("00:00") && checkAgain) {
                // Kiểm tra lại xem có ai chọn NO không
                if ((joinedRoom.getPlayAgainC1() != null && joinedRoom.getPlayAgainC1().equals("NO")) ||
                    (joinedRoom.getPlayAgainC2() != null && joinedRoom.getPlayAgainC2().equals("NO"))) {
                    break; // Thoát vòng lặp nếu có người chọn NO
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ex) {
                    Logger.getLogger(Client.class.getName()).log(Level.SEVERE, null, ex);
                }
                // Cập nhật lại điều kiện
                checkAgain = joinedRoom.getPlayAgainC1() == null || joinedRoom.getPlayAgainC2() == null;
            }
        } 
//        joinedRoom.stopWaiting();
        String result = this.joinedRoom.handlePlayAgain();
        if (result.equals("YES")) {
            joinedRoom.setGameSaved(false);
            joinedRoom.broadcast("ASK_PLAY_AGAIN;YES;" + joinedRoom.getClient1().loginUser + ";" + joinedRoom.getClient2().loginUser);
        } else if (result.equals("NO")) {
            if(!joinedRoom.getCheckAgain()) {
                joinedRoom.broadcast("ASK_PLAY_AGAIN;NO;");
                joinedRoom.setCheckAgain(true);
            } else {
                joinedRoom.setCheckAgain(false);
            }
            
            Room room = ServerRun.roomManager.find(joinedRoom.getId());
            // delete room            
            ServerRun.roomManager.remove(room);
            this.joinedRoom = null;
            this.cCompetitor = null;
        } else if (result == null) {
            System.out.println("da co loi xay ra huhu");
        }
    }
        
    
    // Close app
    private void onReceiveClose() {
        this.loginUser = null;
        ServerRun.clientManager.remove(this);
        onReceiveGetListOnline();
    }
    
    // Get set
    public String getLoginUser() {
        return loginUser;
    }

    public void setLoginUser(String loginUser) {
        this.loginUser = loginUser;
    }

    public Client getcCompetitor() {
        return cCompetitor;
    }

    public void setcCompetitor(Client cCompetitor) {
        this.cCompetitor = cCompetitor;
    }

    public Room getJoinedRoom() {
        return joinedRoom;
    }

    public void setJoinedRoom(Room joinedRoom) {
        this.joinedRoom = joinedRoom;
    }
}
