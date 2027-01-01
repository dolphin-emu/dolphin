// Copyright 2015 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include <QSortFilterProxyModel>

#include "DolphinQt/GameList/ListProxyModel.h"

// This subclass of QSortFilterProxyModel transforms the raw data into a
// single-column large icon + name to be displayed in a QListView.
class GridProxyModel final : public ListProxyModel
{
  Q_OBJECT

  using ListProxyModel::ListProxyModel;

public:
  QVariant data(const QModelIndex& index, int role = Qt::DisplayRole) const override;
};
