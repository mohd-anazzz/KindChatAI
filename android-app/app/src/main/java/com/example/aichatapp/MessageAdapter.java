
package com.example.aichatapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

public class MessageAdapter extends BaseAdapter {

    private final Context context;
    private final List<Message> messages;
    private final String currentUserUid;

    public MessageAdapter(
            Context context,
            List<Message> messages,
            String currentUserUid
    ) {
        this.context = context;
        this.messages = messages;
        this.currentUserUid = currentUserUid;
    }

    private boolean isMyMessage(Message msg) {
        return msg != null
                && msg.senderUid != null
                && currentUserUid != null
                && msg.senderUid.equals(currentUserUid);
    }

    @Override
    public int getCount() {
        return messages.size();
    }

    @Override
    public Object getItem(int position) {
        return messages.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return isMyMessage(messages.get(position)) ? 1 : 0;
    }

    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent
    ) {

        Message msg = messages.get(position);

        boolean mine = isMyMessage(msg);

        int layout = mine
                ? R.layout.right_bubble
                : R.layout.left_bubble;

        if (convertView == null
                || convertView.getTag() == null
                || !convertView.getTag().equals(layout)) {

            convertView = LayoutInflater.from(context)
                    .inflate(layout, parent, false);

            convertView.setTag(layout);
        }

        TextView messageText =
                convertView.findViewById(R.id.msgText);

        String senderName = msg.senderName;

        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = msg.sender;
        }

        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = "Unknown user";
        }

        String senderEmail = msg.senderEmail;

        if (mine) {
            String header = "You";

            if (senderEmail != null && !senderEmail.trim().isEmpty()) {
                header += " · " + senderEmail;
            }

            messageText.setText(header + "\n" + msg.text);

        } else {
            String header = senderName;

            if (senderEmail != null && !senderEmail.trim().isEmpty()) {
                header += " · " + senderEmail;
            }

            messageText.setText(header + "\n" + msg.text);
        }

        return convertView;
    }
}
