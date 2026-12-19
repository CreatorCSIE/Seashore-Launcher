package com.seashore.launcher.launcher.list.local.save;

// ★ Phase 1.5 批 4：getThemeColor 静态导入已退役，色源改 ThemeRefreshUtils.currentThemeColor
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.drawable.DrawableCompat;

import com.seashore.launcher.R;
import com.seashore.launcher.launcher.MainActivity;
import com.seashore.launcher.launcher.mod.Datapack;
import com.seashore.launcher.launcher.uis.game.manager.universal.PackMcManagerUI;

import java.util.ArrayList;

public class DatapackListAdapter extends BaseAdapter {

    private final Context context;
    private final MainActivity activity;
    private final ArrayList<Datapack.Pack> list;
    private final PackMcManagerUI ui;

    public DatapackListAdapter (Context context, MainActivity activity, ArrayList<Datapack.Pack> list, PackMcManagerUI ui) {
        this.context = context;
        this.activity = activity;
        this.list = list;
        this.ui = ui;
    }

    private static class ViewHolder {
        LinearLayout item;
        CheckBox checkBox;
        TextView name;
        TextView info;
    }

    @Override
    public int getCount() {
        return list.size();
    }

    @Override
    public Object getItem(int i) {
        return list.get(i);
    }

    @Override
    public long getItemId(int i) {
        return 0;
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    @Override
    public View getView(int i, View view, ViewGroup viewGroup) {
        final ViewHolder viewHolder;
        if (view == null){
            viewHolder = new ViewHolder();
            view = LayoutInflater.from(context).inflate(R.layout.item_datapack,null);
            viewHolder.item = view.findViewById(R.id.item);
            viewHolder.checkBox = view.findViewById(R.id.check_enable);
            viewHolder.name = view.findViewById(R.id.name);
            viewHolder.info = view.findViewById(R.id.info);
            view.setTag(viewHolder);
        }
        else {
            viewHolder = (ViewHolder) view.getTag();
        }
        Datapack.Pack pack = list.get(i);
        // ★ Phase 1.5 批 5d：item_datapack 根已是 md3_row_select_bg，
        //   绑定时按当前勾选集合还原 activated 态（复用行不再残留上一行选中皮）。
        viewHolder.item.setActivated(ui.packs.contains(pack));
        viewHolder.item.setOnClickListener(view1 -> {
            if (!ui.packs.contains(pack)) {
                ui.packs.add(pack);
            }
            // ★ 旧「launcher_view_selected + HSV 提亮染色」命令式 setBackground 退役，
            //   选中态只走 setActivated（md3_row_select_bg 的 secondaryContainer 态）。
            viewHolder.item.setActivated(true);
        });
        viewHolder.checkBox.setOnCheckedChangeListener(null);
        viewHolder.checkBox.setChecked(pack.isActive());
        viewHolder.checkBox.setOnCheckedChangeListener((compoundButton, b) -> {
            pack.setActive(b);
        });
        viewHolder.name.setText(pack.getId());
        viewHolder.info.setText(pack.getDescription().toString());
        return view;
    }
}
