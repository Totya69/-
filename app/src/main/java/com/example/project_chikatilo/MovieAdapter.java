// MovieAdapter.java
package com.example.project_chikatilo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    private List<Movie> movies;
    private OnMovieClickListener listener;
    private String username;
    private DatabaseHelper dbHelper;

    public interface OnMovieClickListener {
        void onMovieClick(Movie movie);
        void onFavoriteClick(Movie movie, boolean isFavorite);
    }

    public MovieAdapter(List<Movie> movies, OnMovieClickListener listener, String username, DatabaseHelper dbHelper) {
        this.movies = movies;
        this.listener = listener;
        this.username = username;
        this.dbHelper = dbHelper;
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        Movie movie = movies.get(position);
        holder.title.setText(movie.getTitle());
        holder.description.setText(movie.getDescription());

        if (holder.genreBadge != null) {
            holder.genreBadge.setText(movie.getGenre());
            setGenreColors(holder, movie.getGenre());
        }

        // Проверяем, есть ли фильм в избранном
        boolean isFavorite = dbHelper.isMovieInFavorites(username, movie.getTitle());
        updateFavoriteButton(holder.btnFavorite, isFavorite);

        // Обработчик клика на карточку
        holder.itemView.setOnClickListener(v -> listener.onMovieClick(movie));

        // Обработчик клика на кнопку избранного
        holder.btnFavorite.setOnClickListener(v -> {
            boolean newFavoriteState = !isFavorite;
            listener.onFavoriteClick(movie, newFavoriteState);
            updateFavoriteButton(holder.btnFavorite, newFavoriteState);
        });
    }

    private void updateFavoriteButton(ImageView button, boolean isFavorite) {
        if (isFavorite) {
            button.setImageResource(R.drawable.ic_favorite_filled);
            button.setColorFilter(button.getContext().getColor(R.color.slasher_primary));
        } else {
            button.setImageResource(R.drawable.ic_favorite);
            button.setColorFilter(button.getContext().getColor(R.color.text_secondary));
        }
    }

    private void setGenreColors(MovieViewHolder holder, String genre) {
        int primaryColor;
        int darkColor;

        switch (genre) {
            case "Ужасы":
                primaryColor = holder.itemView.getContext().getColor(R.color.horror_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.horror_dark);
                break;
            case "Слэшеры":
                primaryColor = holder.itemView.getContext().getColor(R.color.slasher_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.slasher_dark);
                break;
            case "Детектив":
                primaryColor = holder.itemView.getContext().getColor(R.color.detective_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.detective_dark);
                break;
            case "Боевик":
                primaryColor = holder.itemView.getContext().getColor(R.color.action_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.action_dark);
                break;
            case "Драма":
                primaryColor = holder.itemView.getContext().getColor(R.color.drama_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.drama_dark);
                break;
            default:
                primaryColor = holder.itemView.getContext().getColor(R.color.horror_primary);
                darkColor = holder.itemView.getContext().getColor(R.color.horror_dark);
        }

        if (holder.genreIndicator != null) {
            holder.genreIndicator.setBackgroundColor(primaryColor);
        }
        if (holder.genreBadge != null) {
            holder.genreBadge.setBackgroundColor(primaryColor);
        }
        if (holder.cardView != null) {
            holder.cardView.setCardBackgroundColor(darkColor);
        }
    }

    @Override
    public int getItemCount() {
        return movies.size();
    }

    static class MovieViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView title, description, genreBadge;
        View genreIndicator;
        ImageView btnFavorite;

        public MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardMovie);
            title = itemView.findViewById(R.id.tvTitle);
            description = itemView.findViewById(R.id.tvDescription);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);

            try {
                genreBadge = itemView.findViewById(R.id.tvGenreBadge);
                genreIndicator = itemView.findViewById(R.id.viewGenreIndicator);
            } catch (Exception e) {
                genreBadge = null;
                genreIndicator = null;
            }
        }
    }
}