
package service;

import java.util.*;

public class Question {
    private static final Map<String, String> questions = new HashMap<>();
    private static final Random random = new Random();

    static {
        // Thêm câu hỏi + ảnh
        questions.put("src/image/image1.jpg", "Có bao nhiêu con sứa");
        questions.put("src/image/image2.jpg", "Có bao nhiêu quả cà chua");
        questions.put("src/image/image3.png", "Có bao nhiêu cái kèn");
        questions.put("src/image/image4.jpg", "Có bao nhiêu con bọ rùa");
        questions.put("src/image/image5.png", "Có bao nhiêu con vịt cổ xanh");
        questions.put("src/image/image6.png", "Có bao nhiêu cái pizza");
        questions.put("src/image/image7.png", "Có bao nhiêu con gấu bông");
        questions.put("src/image/image8.png", "Có bao nhiêu con cá sấu");
        questions.put("src/image/image9.png", "Có bao nhiêu cái bút lông vẽ");
        questions.put("src/image/image10.png", "Có bao nhiêu xe cứu hỏa");
        questions.put("src/image/image11.png", "Có bao nhiêu quả dâu tây");
    }

    private final String imagePath;
    private final String questionText;

    public Question(String imagePath, String questionText) {
        this.imagePath = imagePath;
        this.questionText = questionText;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getQuestionText() {
        return questionText;
    }

    // 🔹 Constructor mặc định (không tham số)
    public Question() {
        this.imagePath = null;
        this.questionText = null;
    }

    // 🔹 Lấy câu hỏi theo đường dẫn ảnh
    public String getQuestion(String imagePath) {
        return questions.getOrDefault(imagePath, "Có bao nhiêu đối tượng?");
    }

    // 🔹 Lấy ngẫu nhiên một câu hỏi
    public static Question getRandomQuestion() {
        List<String> keys = new ArrayList<>(questions.keySet());
        String randomPath = keys.get(random.nextInt(keys.size()));
        String randomQuestion = questions.get(randomPath);
        return new Question(randomPath, randomQuestion);
    }
}