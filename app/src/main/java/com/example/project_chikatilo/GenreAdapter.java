package com.example.project_chikatilo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GenreAdapter extends BaseAdapter {
    private Context context;
    private List<String> genres;
    private Map<String, Integer> genreCounts;
    private Map<String, Integer> gradientResources;

    public GenreAdapter(Context context, List<String> genres) {
        this.context = context;
        this.genres = genres;
        this.genreCounts = new HashMap<>();
        this.gradientResources = new HashMap<>();

        genreCounts.put("Ужасы", 5);
        genreCounts.put("Слэшеры", 5);
        genreCounts.put("Детектив", 5);
        genreCounts.put("Боевик", 5);
        genreCounts.put("Драма", 5);

        gradientResources.put("Ужасы", R.drawable.gradient_horrors);
        gradientResources.put("Слэшеры", R.drawable.gradient_slashers);
        gradientResources.put("Детектив", R.drawable.gradient_detective);
        gradientResources.put("Боевик", R.drawable.gradient_action);
        gradientResources.put("Драма", R.drawable.gradient_drama);
    }

    @Override
    public int getCount() { return genres.size(); }

    @Override
    public Object getItem(int position) { return genres.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_genre, parent, false);
        }

        String genre = genres.get(position);
        CardView cardGenre = convertView.findViewById(R.id.cardGenre);
        TextView tvGenreName = convertView.findViewById(R.id.tvGenreName);
        TextView tvMovieCount = convertView.findViewById(R.id.tvMovieCount);

        tvGenreName.setText(genre);
        tvMovieCount.setText(genreCounts.get(genre) + " фильмов");

        setGenreBackground(cardGenre, genre);

        return convertView;
    }

    private void setGenreBackground(CardView cardView, String genre) {
        Integer gradientResource = gradientResources.get(genre);
        if (gradientResource != null) {
            cardView.setBackgroundResource(gradientResource);
        } else {
            cardView.setBackgroundResource(R.drawable.gradient_horrors);
        }
    }
}