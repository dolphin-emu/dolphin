// Copyright 2017 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "DolphinQt/GameList/ListProxyModel.h"

#include "DolphinQt/GameList/GameListModel.h"

ListProxyModel::ListProxyModel(QObject* parent) : QSortFilterProxyModel(parent)
{
  setDynamicSortFilter(true);

  // Make e.g. "Mega Man 10" come after "Mega Man 2".
  m_collator.setNumericMode(true);
}

bool ListProxyModel::filterAcceptsRow(int source_row, const QModelIndex& source_parent) const
{
  GameListModel* glm = qobject_cast<GameListModel*>(sourceModel());
  return glm->ShouldDisplayGameListItem(source_row);
}

bool ListProxyModel::lessThan(const QModelIndex& left, const QModelIndex& right) const
{
  const auto left_data = left.data(sortRole());
  const auto right_data = right.data(sortRole());

  const auto result = CompareData(left_data, right_data, m_collator);

  if (result != 0)
    return result < 0;

  // If two items are otherwise equal, compare them by their title
  const auto left_title = sourceModel()
                              ->index(left.row(), static_cast<int>(GameListModel::Column::Title))
                              .data()
                              .toString();
  const auto right_title = sourceModel()
                               ->index(right.row(), static_cast<int>(GameListModel::Column::Title))
                               .data()
                               .toString();
  return CompareData(left_title, right_title, m_collator) < 0;
}

int ListProxyModel::CompareData(const QVariant& left, const QVariant& right,
                                const QCollator& collator)
{
#if QT_VERSION >= QT_VERSION_CHECK(6, 12, 0)
  // TODO: Eliminate `CompareData` function and use `compareData` directly.
  const auto result = compareData(left, right, collator);
#else
  if (left.metaType() == QMetaType::fromType<QString>())
    return collator.compare(left.toString(), right.toString());

  const auto result = QVariant::compare(left, right);
#endif
  if (result < 0)
    return -1;
  if (result > 0)
    return 1;
  return 0;
}
