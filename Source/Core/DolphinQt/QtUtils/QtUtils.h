// Copyright 2024 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include <string_view>
#include <utility>

#include <QLabel>
#include <QStyle>

class QDateTimeEdit;
class QWidget;

namespace QtUtils
{

void ShowFourDigitYear(QDateTimeEdit* widget);

QWidget* CreateIconWarning(QWidget* parent, QStyle::StandardPixmap standard_pixmap, QLabel* label);

// Similar to QWidget::adjustSize except maximum size is 9/10 of screen rather than 2/3.
void AdjustSizeWithinScreen(QWidget* widget);

// Centers the widget on its parent. It should be called after any adjustments to the widget's size
// has been applied.
void CenterOnParentWindow(QWidget* widget);

// A QWidget that returns the minimumSizeHint as the primary sizeHint.
// Useful for QListWidget which hints a fairly large height even when entirely empty.
// Usage: QtUtils::MinimumSizeHintWidget<QListWidget>
template <typename Widget>
class MinimumSizeHintWidget : public Widget
{
public:
  using Widget::Widget;

  // Note: Some widget (e.g. QPushButton) minimumSizeHint implementations themselves use sizeHint,
  //  which would cause this to stack overflow.
  QSize sizeHint() const override { return Widget::minimumSizeHint(); }
};

// A QLabel that determines its size hints from an alternate, fixed string instead of its text.
// Useful for labels whose displayed text changes (e.g. slider values) while the allocated space
// should remain stable. Call SetSizeHintText with the widest expected value.
class FixedSizeLabel : public QLabel
{
public:
  using QLabel::QLabel;

  void SetSizeHintText(QString text)
  {
    m_size_hint_text = std::move(text);
    updateGeometry();
  }

  QSize sizeHint() const override
  {
    if (m_size_hint_text.isEmpty())
      return QLabel::sizeHint();
    return fontMetrics().boundingRect(m_size_hint_text).size();
  }

  // Pin the minimum size as well, otherwise the layout can still resize the label below the
  // hinted width (a simple QLabel refuses to shrink below its text).
  QSize minimumSizeHint() const override { return sizeHint(); }

private:
  QString m_size_hint_text;
};

// Opens the folder of the given file (and also selects the file on supported platforms).
void ShowFileInFolder(std::string_view file_path);

}  // namespace QtUtils
