package ru.terehov.bookdepository;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

public class PhotoDetailFragment extends DialogFragment {
    private static final String ARG_PHOTO_PATH = "photo_path";

    public static PhotoDetailFragment newInstance(String photoPath) {
        Bundle args = new Bundle();
        args.putString(ARG_PHOTO_PATH, photoPath);
        PhotoDetailFragment fragment = new PhotoDetailFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String photoPath = getArguments().getString(ARG_PHOTO_PATH);

        View v = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_photo, null);
        ImageView imageView = v.findViewById(R.id.dialog_photo_view);

        Bitmap bitmap = PictureUtils.getScaledBitmap(photoPath, getActivity());
        imageView.setImageBitmap(bitmap);

        return new AlertDialog.Builder(getActivity())
                .setView(v)
                .setPositiveButton(android.R.string.ok, null)
                .create();
    }
}