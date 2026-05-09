package model;

/**
 * 聊天消息对象。
 * type 为 GROUP 表示群聊，PRIVATE 表示私聊。
 */
public class ChatMessage {

    private String type;
    private String fromUser;
    private String fromNickname;
    private String toUser;
    private String content;
    private long time;
    private boolean voiceMessage;
    private String voiceFilePath;
    private int voiceSeconds;

    public ChatMessage(String type, String fromUser, String fromNickname, String toUser, String content, long time) {
        this.type = type;
        this.fromUser = fromUser;
        this.fromNickname = fromNickname;
        this.toUser = toUser;
        this.content = content;
        this.time = time;
        this.voiceMessage = false;
        this.voiceFilePath = "";
        this.voiceSeconds = 0;
    }

    public static ChatMessage createVoiceMessage(String type, String fromUser, String fromNickname,
                                                 String toUser, String voiceFilePath, int voiceSeconds, long time) {
        ChatMessage message = new ChatMessage(type, fromUser, fromNickname, toUser, "", time);
        message.voiceMessage = true;
        message.voiceFilePath = voiceFilePath;
        message.voiceSeconds = voiceSeconds;
        return message;
    }

    public String getType() {
        return type;
    }

    public String getFromUser() {
        return fromUser;
    }

    public String getFromNickname() {
        return fromNickname;
    }

    public String getToUser() {
        return toUser;
    }

    public String getContent() {
        return content;
    }

    public long getTime() {
        return time;
    }

    public boolean isVoiceMessage() {
        return voiceMessage;
    }

    public String getVoiceFilePath() {
        return voiceFilePath;
    }

    public int getVoiceSeconds() {
        return voiceSeconds;
    }
}
