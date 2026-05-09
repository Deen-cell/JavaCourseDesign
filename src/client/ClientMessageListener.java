package client;

import model.ChatMessage;
import model.UserInfo;

import java.util.List;

/**
 * 客户端收到服务端消息后的回调接口。
 */
public interface ClientMessageListener {

    void onUserList(List<UserInfo> userList);

    void onChatMessage(ChatMessage message);

    void onDisconnected();
}
