#!/usr/bin/env python3
"""Generate the adaptive grid layouts so row count always matches zone count
(no empty trailing row). Writes into app/src/main/res/layout/.

Variants:
  widget_wide_4x2.xml        -> 2 columns, 1 row  (filled 1-2)
  widget_wide_4x2_2row.xml   -> 2 columns, 2 rows (filled 3)
  widget_wide_4x2_4col.xml   -> 4 columns, 1 row  (filled 4)
  widget_wide_4x2_4col2.xml  -> 4 columns, 2 rows (filled 5-6)
"""
import os

OUT = os.path.join(os.path.dirname(__file__), "..",
                   "app", "src", "main", "res", "layout")

MAIN = '''    <TextView
        android:id="@+id/mainTime"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_alignParentStart="true" android:layout_alignParentTop="true"
        android:textColor="@color/accent" android:textSize="@dimen/main_time_size"
        android:fontFamily="monospace" android:textStyle="bold"
        android:letterSpacing="0.02" android:text="00:00" />

    <TextView
        android:id="@+id/mainCity"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_toEndOf="@id/mainTime" android:layout_alignTop="@id/mainTime"
        android:layout_marginStart="10dp" android:textColor="@color/text_primary"
        android:textSize="@dimen/label_size" android:textStyle="bold" android:text="Local" />

    <TextView
        android:id="@+id/mainDay"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_toEndOf="@id/mainTime" android:layout_below="@id/mainCity"
        android:layout_marginStart="10dp" android:textColor="@color/text_muted"
        android:textSize="@dimen/sec_label_size" android:text="MON" />

    <FrameLayout
        android:id="@+id/dividerMain"
        android:layout_width="match_parent" android:layout_height="1dp"
        android:layout_below="@id/mainTime" android:layout_marginTop="2dp"
        android:layout_marginBottom="2dp" android:background="@color/divider" />
'''

CITIES = ["Tokyo", "London", "New York", "Sydney", "Dubai", "Los Angeles"]


def cell(i, time_sp, visible, span):
    vis = "" if visible else '\n            android:visibility="gone"'
    spanattr = f' android:layout_columnSpan="{span}"' if span > 1 else ""
    return f'''        <RelativeLayout android:id="@+id/secRow{i}"
            android:layout_width="0dp" android:layout_height="0dp"
            android:layout_columnWeight="1" android:layout_rowWeight="1"{spanattr}
            android:layout_marginTop="2dp" android:padding="3dp"{vis}>
            <TextView android:id="@+id/sec{i}Time"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_centerInParent="true" android:fontFamily="monospace"
                android:textColor="@color/text_primary" android:textSize="{time_sp}sp"
                android:text="00:00" />
            <TextView android:id="@+id/sec{i}Label"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_above="@id/sec{i}Time" android:layout_centerHorizontal="true"
                android:maxLines="1" android:ellipsize="end"
                android:textColor="@color/text_muted" android:textSize="@dimen/sec_label_size"
                android:text="{CITIES[i-1]}" />
        </RelativeLayout>
'''


def layout(fname, cols, rows, cells, time_sp, spans=None):
    body = []
    for i in range(1, cells + 1):
        visible = i <= cells  # all cells in this file are used; hide extras below
        span = (spans or {}).get(i, 1)
        # hide cells beyond the count this file is meant for is handled by renderer;
        # here every cell present is potentially visible, default gone for 3+.
        vis = i <= 2 if cols == 2 and cells == 2 else True
        body.append(cell(i, time_sp, (i <= 2 and cells == 2) or cells > 2, span))
    # Simpler: first two visible, rest gone (renderer toggles anyway)
    body = []
    for i in range(1, cells + 1):
        visible = i <= 2
        span = (spans or {}).get(i, 1)
        vis = "" if visible else '\n            android:visibility="gone"'
        spanattr = f' android:layout_columnSpan="{span}"' if span > 1 else ""
        body.append(
            f'''        <RelativeLayout android:id="@+id/secRow{i}"
            android:layout_width="0dp" android:layout_height="0dp"
            android:layout_columnWeight="1" android:layout_rowWeight="1"{spanattr}
            android:layout_marginTop="2dp" android:padding="3dp"{vis}>
            <TextView android:id="@+id/sec{i}Time"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_centerInParent="true" android:fontFamily="monospace"
                android:textColor="@color/text_primary" android:textSize="{time_sp}sp"
                android:text="00:00" />
            <TextView android:id="@+id/sec{i}Label"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_above="@id/sec{i}Time" android:layout_centerHorizontal="true"
                android:maxLines="1" android:ellipsize="end"
                android:textColor="@color/text_muted" android:textSize="@dimen/sec_label_size"
                android:text="{CITIES[i-1]}" />
        </RelativeLayout>
'''
        )
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widgetRoot"
    android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/widget_bg_midnight" android:padding="@dimen/widget_padding">

{MAIN}
    <GridLayout
        android:id="@+id/secGrid"
        android:layout_width="match_parent" android:layout_height="match_parent"
        android:layout_below="@id/dividerMain" android:layout_alignParentBottom="true"
        android:useDefaultMargins="false"
        android:columnCount="{cols}" android:rowCount="{rows}">

{"".join(body)}    </GridLayout>
</RelativeLayout>
'''
    path = os.path.join(OUT, fname)
    with open(path, "w", encoding="utf-8") as f:
        f.write(xml)
    print("wrote", path)


def main():
    os.makedirs(OUT, exist_ok=True)
    layout("widget_wide_4x2.xml", cols=2, rows=1, cells=2, time_sp=22)
    layout("widget_wide_4x2_2row.xml", cols=2, rows=2, cells=4, time_sp=20)
    layout("widget_wide_4x2_4col.xml", cols=4, rows=1, cells=4, time_sp=17)
    layout("widget_wide_4x2_4col2.xml", cols=4, rows=2, cells=6, time_sp=16,
           spans={5: 2, 6: 2})


if __name__ == "__main__":
    main()
