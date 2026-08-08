package com.whatsapp.vibrationmonitor;

import android.os.Parcel;
import android.os.Parcelable;

/** One message from a WhatsApp notification's MessagingStyle history, plus a local
  * copy of any attached photo (see WhatsAppNotificationListener.extractThreadMessages) -
  * carried from the listener to LockScreenAlertActivity via an Intent extra, since the
  * original content:// photo Uri is only readable while the notification is live. */
public class ThreadMessage implements Parcelable {
    public final String sender;
    public final String text;
    public final long timestampMillis;
    public final String localPhotoPath; // null if this message has no photo

    public ThreadMessage(String sender, String text, long timestampMillis, String localPhotoPath) {
        this.sender = sender;
        this.text = text;
        this.timestampMillis = timestampMillis;
        this.localPhotoPath = localPhotoPath;
    }

    protected ThreadMessage(Parcel in) {
        sender = in.readString();
        text = in.readString();
        timestampMillis = in.readLong();
        localPhotoPath = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sender);
        dest.writeString(text);
        dest.writeLong(timestampMillis);
        dest.writeString(localPhotoPath);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<ThreadMessage> CREATOR = new Creator<ThreadMessage>() {
        @Override
        public ThreadMessage createFromParcel(Parcel in) {
            return new ThreadMessage(in);
        }

        @Override
        public ThreadMessage[] newArray(int size) {
            return new ThreadMessage[size];
        }
    };
}
