package com.weidong.sudoku.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.weidong.sudoku.R;
import com.weidong.sudoku.model.RankingItem;
import java.util.List;

public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.ViewHolder> {
    private List<RankingItem> items;
    private Context context;

    // 构造函数需要 Context 参数
    public RankingAdapter(Context context) {
        this.context = context;
    }

    public void setItems(List<RankingItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.ranking_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RankingItem item = items.get(position);
        holder.tvRank.setText(String.valueOf(item.getRank()));
        holder.tvNickname.setText(item.getNickname());
        holder.tvValue.setText(String.valueOf(item.getValue()));

        // 高亮当前用户行
        if (item.isCurrentUser()) {
            holder.itemView.setBackgroundColor(ContextCompat.getColor(context, R.color.current_user_bg));
            holder.tvRank.setTextColor(ContextCompat.getColor(context, R.color.current_user_text));
            holder.tvNickname.setTextColor(ContextCompat.getColor(context, R.color.current_user_text));
            holder.tvValue.setTextColor(ContextCompat.getColor(context, R.color.current_user_text));
        } else {
            holder.itemView.setBackgroundColor(Color.WHITE);
            holder.tvRank.setTextColor(ContextCompat.getColor(context, R.color.default_text));
            holder.tvNickname.setTextColor(ContextCompat.getColor(context, R.color.default_text));
            holder.tvValue.setTextColor(ContextCompat.getColor(context, R.color.default_text));
        }

        // 无障碍描述
        String description = String.format("%s：%d名，%s，值：%d",
                item.isCurrentUser() ? "我的排名" : "排名",
                item.getRank(), item.getNickname(), item.getValue());
        holder.itemView.setContentDescription(description);
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvNickname, tvValue;

        public ViewHolder(View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_rank);
            tvNickname = itemView.findViewById(R.id.tv_nickname);
            tvValue = itemView.findViewById(R.id.tv_value);
        }
    }
}